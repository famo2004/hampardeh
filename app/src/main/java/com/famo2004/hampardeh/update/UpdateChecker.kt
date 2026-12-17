package com.famo2004.hampardeh.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.notify.ChatNotifier
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val androidVersion: String,
    val androidTag: String,
    val apkUrl: String?,
    val windowsVersion: String?,
    val windowsTag: String?,
    val windowsUrl: String?,
    val webUrl: String = UpdateChecker.WEB_URL
)

/** Checks GitHub releases for a newer Android/Windows version and notifies the user. */
object UpdateChecker {
    const val WEB_URL = "https://famo2004.github.io/wmt/"
    private const val RELEASES_URL = "https://api.github.com/repos/famo2004/wmt/releases?per_page=30"
    private val androidTagRx = Regex("^v(\\d+\\.\\d+\\.\\d+)$")
    private val winTagRx = Regex("^win-v(\\d+\\.\\d+\\.\\d+)$")

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun currentVersion(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
    } catch (_: Exception) {
        "0.0.0"
    }

    fun isNewer(remote: String, current: String): Boolean {
        fun parts(s: String): List<Int> = s.trim().split('.').map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /** Blocking network call; call from an IO dispatcher. Returns null when offline or no releases. */
    fun fetch(): UpdateInfo? {
        val req = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WMT-Android")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val arr = JSONArray(body)
            var androidVer = "0.0.0"
            var androidTag = ""
            var apkUrl: String? = null
            var winVer = "0.0.0"
            var winTag = ""
            var winUrl: String? = null
            for (i in 0 until arr.length()) {
                val rel = arr.optJSONObject(i) ?: continue
                if (rel.optBoolean("draft", false)) continue
                val tag = rel.optString("tag")
                val assets = rel.optJSONArray("assets")
                var firstApk: String? = null
                var universalApk: String? = null
                var firstExe: String? = null
                if (assets != null) {
                    for (j in 0 until assets.length()) {
                        val a = assets.optJSONObject(j) ?: continue
                        val url = a.optString("browser_download_url")
                        val name = a.optString("name").lowercase()
                        if (name.endsWith(".apk")) {
                            if (firstApk == null) firstApk = url
                            if (name.contains("universal")) universalApk = url
                        } else if (name.endsWith(".exe")) {
                            if (firstExe == null) firstExe = url
                        }
                    }
                }
                val am = androidTagRx.matchEntire(tag)
                if (am != null && (universalApk != null || firstApk != null)) {
                    val v = am.groupValues[1]
                    if (isNewer(v, androidVer)) {
                        androidVer = v
                        androidTag = tag
                        apkUrl = universalApk ?: firstApk
                    }
                }
                val wm = winTagRx.matchEntire(tag)
                if (wm != null && firstExe != null) {
                    val v = wm.groupValues[1]
                    if (isNewer(v, winVer)) {
                        winVer = v
                        winTag = tag
                        winUrl = firstExe
                    }
                }
            }
            if (androidTag.isBlank() && winTag.isBlank()) return null
            return UpdateInfo(
                androidVersion = androidVer,
                androidTag = androidTag,
                apkUrl = apkUrl,
                windowsVersion = winVer.takeIf { winTag.isNotBlank() },
                windowsTag = winTag.takeIf { it.isNotBlank() },
                windowsUrl = winUrl
            )
        }
    }

    /** Posts the "new version" notification once per Android release tag. */
    fun notifyIfNeeded(context: Context, info: UpdateInfo) {
        val current = currentVersion(context)
        if (!isNewer(info.androidVersion, current)) return
        val prefs = context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
        if (prefs.getString("update_notified_tag", "") == info.androidTag) return
        prefs.edit().putString("update_notified_tag", info.androidTag).apply()
        ChatNotifier.notifyUpdate(context, info.androidVersion, info.apkUrl)
    }

    /** Starts a direct APK download with the system DownloadManager (notification + Downloads folder). */
    fun downloadApk(context: Context, info: UpdateInfo) {
        val url = info.apkUrl ?: return
        val fileName = "WMT-v${info.androidVersion}.apk"
        if (Build.VERSION.SDK_INT >= 29) {
            val ok = runCatching {
                val dm = context.getSystemService(DownloadManager::class.java) ?: return@runCatching false
                val req = DownloadManager.Request(Uri.parse(url))
                    .setTitle("WMT v${info.androidVersion}")
                    .setDescription(context.getString(R.string.app_name))
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(true)
                dm.enqueue(req)
                true
            }.getOrDefault(false)
            if (ok) {
                Toast.makeText(context, R.string.update_downloading, Toast.LENGTH_LONG).show()
                return
            }
        }
        openUrl(context, url)
    }

    fun openUrl(context: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
