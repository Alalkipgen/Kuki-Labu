package com.kukilabu.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** When Drive sync runs: [WorkSyncScheduler], or a recording fake in tests. */
interface SyncScheduler {
    /** A sync once there is internet, unless one is already waiting or running. */
    fun syncSoon()

    /** A sync once there is internet, starting over any waiting or running one (the reader asked). */
    fun syncNow()

    /** A sync about once a day while signed in. */
    fun keepDaily()

    fun stop()
}

/** What the Account card shows while a sync is under way. */
enum class SyncActivity { IDLE, SYNCING, WAITING }

/** The app holds the one [DriveSync] the worker runs. */
interface DriveSyncHost {
    val driveSync: DriveSync
}

/** Drive sync's runs through WorkManager, which waits for a connection and retries with back-off. */
class WorkSyncScheduler(context: Context) : SyncScheduler {
    private val context = context.applicationContext
    private val work get() = WorkManager.getInstance(context)
    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    override fun syncSoon() = once(ExistingWorkPolicy.KEEP)

    override fun syncNow() = once(ExistingWorkPolicy.REPLACE)

    override fun keepDaily() {
        val request = PeriodicWorkRequestBuilder<DriveSyncWorker>(1, TimeUnit.DAYS)
            .setConstraints(online)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        work.enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun stop() {
        work.cancelUniqueWork(ONCE)
        work.cancelUniqueWork(DAILY)
    }

    val activity: Flow<SyncActivity> by lazy {
        combine(
            work.getWorkInfosForUniqueWorkFlow(ONCE),
            work.getWorkInfosForUniqueWorkFlow(DAILY),
        ) { once, daily -> activityOf(once.map { it.state }, daily.map { it.state }) }
    }

    private fun once(policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<DriveSyncWorker>()
            .setConstraints(online)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        work.enqueueUniqueWork(ONCE, policy, request)
    }

    companion object {
        private const val ONCE = "drive-sync"
        private const val DAILY = "drive-sync-daily"
        private const val BACKOFF_SECONDS = 30L

        /** Running is syncing; an asked-for sync not yet running waits for internet or its next try. */
        fun activityOf(once: List<WorkInfo.State>, daily: List<WorkInfo.State>): SyncActivity = when {
            WorkInfo.State.RUNNING in once || WorkInfo.State.RUNNING in daily -> SyncActivity.SYNCING
            WorkInfo.State.ENQUEUED in once || WorkInfo.State.BLOCKED in once -> SyncActivity.WAITING
            else -> SyncActivity.IDLE
        }

        internal fun stopDaily(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(DAILY)
        }
    }
}

/** One Drive sync in the background; no connection or a busy Drive tries again later. */
class DriveSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val outcome = (applicationContext as DriveSyncHost).driveSync.run()
        return when {
            outcome == DriveSync.Outcome.Retry && runAttemptCount < MAX_TRIES -> Result.retry()
            outcome == DriveSync.Outcome.NotSignedIn ||
                outcome == DriveSync.Outcome.Stopped(SyncProblem.DELETED_ELSEWHERE) -> {
                WorkSyncScheduler.stopDaily(applicationContext)
                Result.success()
            }
            // Out of tries, or stopped for the reader: the next trigger tries again.
            else -> Result.success()
        }
    }

    private companion object {
        const val MAX_TRIES = 8
    }
}
