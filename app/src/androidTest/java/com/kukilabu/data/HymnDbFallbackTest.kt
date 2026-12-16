package com.kukilabu.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukilabu.data.db.HymnDb
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * hymns.db is only a copy of the bundled pack: a file at a version with no
 * migration path is started over (and re-imported) instead of crashing the
 * app at open.
 */
@RunWith(AndroidJUnit4::class)
class HymnDbFallbackTest {

    @Test
    fun aVersionWithNoMigrationStartsTheCorpusOver() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(NAME)
        val path = context.getDatabasePath(NAME).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { raw ->
            raw.execSQL("CREATE TABLE leftover (x INTEGER)")
            raw.version = 2 // a newer schema than this build knows
        }
        val db = HymnDb.open(context, NAME)
        try {
            assertEquals(0, runBlocking { db.hymns().hymnCount() })
        } finally {
            db.close()
            context.deleteDatabase(NAME)
        }
    }

    private companion object {
        const val NAME = "hymns-fallback-test.db"
    }
}
