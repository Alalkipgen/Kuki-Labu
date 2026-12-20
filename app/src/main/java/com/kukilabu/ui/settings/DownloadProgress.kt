package com.kukilabu.ui.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A sheet's progress callback for a download. Reports come from the
 * download's thread; each one is posted to [scope] (the sheet's main
 * thread scope) and applied only while [download] still runs. A report
 * already on its way when the reader taps Cancel is dropped, instead of
 * putting the sheet back to Downloading after Cancel set it to the
 * update again.
 */
internal fun progressWhileActive(scope: CoroutineScope, download: Job, apply: (Int) -> Unit): (Int) -> Unit =
    { percent -> scope.launch { if (download.isActive) apply(percent) } }
