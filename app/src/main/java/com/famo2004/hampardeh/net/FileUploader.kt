package com.famo2004.hampardeh.net

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Uploads a phone film to a free anonymous host and returns a DIRECT playback link.
 * pomf2.lain.la is reachable without an account and serves real files with Range/seek support
 * (Content-Type video/mp4), so ExoPlayer/desktop/web can all play it directly. Limit ~1 GiB.
 * (temp.sh / tmpfiles.org return HTML pages instead of direct video files, so they were removed.)
 */
object FileUploader {
    const val SERVICE = "pomf2.lain.la"
    private const val UPLOAD_URL = "https://pomf2.lain.la/upload.php"

    data class UploadResult(val url: String, val service: String)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun upload(
        context: Context,
        uri: Uri,
        name: String,
        service: String = SERVICE,
        onProgress: (Float) -> Unit = {},
        onResult: (Result<UploadResult>) -> Unit
    ) {
        Thread {
            val result = runCatching { doUpload(context, uri, name, onProgress) }
            onResult(result)
        }.start()
    }

    private fun doUpload(
        context: Context,
        uri: Uri,
        name: String,
        onProgress: (Float) -> Unit
    ): UploadResult {
        val resolver = context.applicationContext.contentResolver
        val size = querySize(context, uri)
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val safeName = name.substringAfterLast('/').ifBlank { "film.mp4" }.replace("\"", "")
        val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files[]", safeName, body)
            .build()
        val req = Request.Builder()
            .url(UPLOAD_URL)
            .header("User-Agent", "WMT-Android")
            .header("Accept", "application/json")
            .post(multipart)
            .build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val json = JSONObject(text)
            if (!json.optBoolean("success", true)) error("upload rejected")
            val files = json.optJSONArray("files")
            val url = files?.optJSONObject(0)?.optString("url").orEmpty()
            if (url.isBlank()) error("pomf2: no url")
            return UploadResult(url, SERVICE)
        }
    }

    private fun querySize(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
        } ?: -1L
    }.getOrDefault(-1L)

    private class ProgressUriBody(
        private val resolver: android.content.ContentResolver,
        private val uri: Uri,
        private val mediaType: okhttp3.MediaType,
        private val total: Long,
        private val onProgress: (Float) -> Unit
    ) : RequestBody() {
        override fun contentType() = mediaType
        override fun contentLength(): Long = if (total > 0) total else -1L

        override fun writeTo(sink: BufferedSink) {
            resolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var lastEmit = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    sink.write(buf, 0, n)
                    done += n
                    if (total > 0 && (done - lastEmit > total / 100 || done - lastEmit > 512 * 1024)) {
                        lastEmit = done
                        onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
                onProgress(1f)
            } ?: error("Cannot read file")
        }
    }
}
