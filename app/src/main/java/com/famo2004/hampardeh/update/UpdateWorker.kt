package com.famo2004.hampardeh.update

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/** Periodic background check (WorkManager) so old installs get a notification for new releases. */
class UpdateWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val info = runCatching { UpdateChecker.fetch() }.getOrNull() ?: return Result.retry()
        runCatching { UpdateChecker.notifyIfNeeded(applicationContext, info) }
        return Result.success()
    }
}
