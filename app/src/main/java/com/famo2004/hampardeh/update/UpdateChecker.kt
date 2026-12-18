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
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val androidVersion: String,
    val androidTag: String,
    val apkUrl: String?,
    val windowsVersion: String?,
    val windowsTag: String?,
    val windowsUrl: String?,
    val webUrl: String = UpdateChecker.WEB_URL,
    val publishedAt: String? = null
)

/** Checks GitHub releases for a newer Android/Windows version and notifies the user. */
object UpdateChecker {
    const val WEB_URL = "https://famo2004.github.io/wmt/"
    private const val RELEASES_URL = "https://api.github.com/repos/famo2004/wmt/releases?per_page=30"
    private const val ATOM_URL = "https://github.com/famo2004/wmt/releases.atom"
    private val VERSION_URLS = listOf(
        "https://cdn.jsdelivr.net/gh/famo2004/wmt@main/version.json",
        "https://raw.githubusercontent.com/famo2004/wmt/main/version.json"
    )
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
        val manifest = runCatching { fetchVersionJson() }.getOrNull()
        if (manifest != null) return manifest
        val api = runCatching { fetchApi() }.getOrNull()
        if (api != null) return api
        return runCatching { fetchAtom() }.getOrNull()
    }

    private fun fetchVersionJson(): UpdateInfo? {
        for (url in VERSION_URLS) {
            val res = runCatching {
                val req = Request.Builder().url(url).header("User-Agent", "WMT-Android").build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty()
                    val root = JSONObject(body)
                    val a = root.optJSONObject("android")
                    val w = root.optJSONObject("windows")
                    val aVer = a?.optString("version").orEmpty()
                    if (aVer.isBlank()) return@use null
                    UpdateInfo(
                        androidVersion = aVer,
                        androidTag = a?.optString("tag") ?: "v$aVer",
                        apkUrl = a?.optString("url")?.takeIf { it.isNotBlank() },
                        windowsVersion = w?.optString("version")?.takeIf { it.isNotBlank() },
                        windowsTag = w?.optString("tag")?.takeIf { it.isNotBlank() },
                        windowsUrl = (w?.optString("installerUrl")?.takeIf { it.isNotBlank() }
                            ?: w?.optString("portableUrl")?.takeIf { it.isNotBlank() }),
                        webUrl = root.optString("webUrl").takeIf { it.isNotBlank() } ?: WEB_URL,
                        publishedAt = a?.optString("publishedAt")?.take(10)?.takeIf { it.length == 10 }
                            ?: w?.optString("publishedAt")?.take(10)
                    )
                }
            }.getOrNull()
            if (res != null) return res
        }
        return null
    }

    private fun fetchAtom(): UpdateInfo? {
        val req = Request.Builder().url(ATOM_URL).header("User-Agent", "WMT-Android").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val xml = resp.body?.string().orEmpty()
            val entryRx = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
            val titleRx = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            val updatedRx = Regex("<updated>(.*?)</updated>")
            var androidVer = "0.0.0"
            var androidTag = ""
            var apkUrl: String? = null
            var androidDate: String? = null
            var winVer = "0.0.0"
            var winTag = ""
            var winUrl: String? = null
            var winDate: String? = null
            for (em in entryRx.findAll(xml)) {
                val block = em.groupValues[1]
                val tag = titleRx.find(block)?.groupValues?.get(1)?.trim().orEmpty()
                val date = updatedRx.find(block)?.groupValues?.get(1)?.take(10)
                val am = androidTagRx.matchEntire(tag)
                if (am != null) {
                    val v = am.groupValues[1]
                    if (isNewer(v, androidVer)) {
                        androidVer = v; androidTag = tag; androidDate = date
                        apkUrl = "https://github.com/famo2004/wmt/releases/download/$tag/WMT-$tag-universal.apk".replace("/WMT-$tag", "/WMT-$tag")
                            .replace("WMT-v$v", "WMT-v$v")
                    }
                }
                val wm = winTagRx.matchEntire(tag)
                if (wm != null) {
                    val v = wm.groupValues[1]
                    if (isNewer(v, winVer)) {
                        winVer = v; winTag = tag; winDate = date
                        winUrl = "https://github.com/famo2004/wmt/releases/download/$tag/WMT-$v-portable.exe"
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
                windowsUrl = winUrl,
                publishedAt = androidDate ?: winDate
            )
        }
    }

    private fun fetchApi(): UpdateInfo? {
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
            var androidDate: String? = null
            var winDate: String? = null
            for (i in 0 until arr.length()) {
                val rel = arr.optJSONObject(i) ?: continue
                if (rel.optBoolean("draft", false)) continue
                val tag = rel.optString("tag")
                val pub = rel.optString("published_at").take(10).takeIf { it.length == 10 }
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
                        androidDate = pub
                    }
                }
                val wm = winTagRx.matchEntire(tag)
                if (wm != null && firstExe != null) {
                    val v = wm.groupValues[1]
                    if (isNewer(v, winVer)) {
                        winVer = v
                        winTag = tag
                        winUrl = firstExe
                        winDate = pub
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
                windowsUrl = winUrl,
                publishedAt = androidDate ?: winDate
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
