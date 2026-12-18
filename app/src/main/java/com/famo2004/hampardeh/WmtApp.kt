package com.famo2004.hampardeh

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.famo2004.hampardeh.notify.ChatNotifier
import com.famo2004.hampardeh.update.UpdateWorker
import java.util.concurrent.TimeUnit
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

class WmtApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ChatNotifier.ensureChannels(this)
        runCatching {
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setInitialDelay(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "wmt_update_check", ExistingPeriodicWorkPolicy.UPDATE, request
            )
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val text = "WMT crash at ${Date()}\n${sw.toString()}".takeLast(12000)
                File(filesDir, CRASH_FILE).writeText(text)
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    companion object {
        private const val CRASH_FILE = "last_crash.txt"

        fun lastCrash(context: android.content.Context): String? = runCatching {
            val f = File(context.applicationContext.filesDir, CRASH_FILE)
            if (f.exists()) f.readText() else null
        }.getOrNull()

        fun clearCrash(context: android.content.Context) {
            runCatching { File(context.applicationContext.filesDir, CRASH_FILE).delete() }
        }
    }
}
