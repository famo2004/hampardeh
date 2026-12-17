package com.famo2004.hampardeh.net

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Uploads a phone film to a free anonymous host and returns a direct playback link.
 * Supported services (both reachable from Iran without an account):
 *  - temp.sh  : multipart POST https://temp.sh/upload, files up to 4 GB, expire after 3 days.
 *  - tmpfiles.org : multipart POST https://tmpfiles.org/api/v1/upload, smaller files.
 * pixeldrain needs an account/API key, so it is offered through the Telegram bot hand-off.
 */
object FileUploader {
    const val SERVICE_TEMPSH = "temp.sh"
    const val SERVICE_TMPFILES = "tmpfiles.org"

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
        service: String,
        onProgress: (Float) -> Unit = {},
        onResult: (Result<UploadResult>) -> Unit
    ) {
        Thread {
            val result = runCatching { doUpload(context, uri, name, service, onProgress) }
            onResult(result)
        }.start()
    }

    private fun doUpload(
        context: Context,
        uri: Uri,
        name: String,
        service: String,
        onProgress: (Float) -> Unit
    ): UploadResult {
        val resolver = context.applicationContext.contentResolver
        val size = querySize(context, uri)
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val safeName = name.substringAfterLast('/').ifBlank { "film.mp4" }.replace("\"", "")
        val body = ProgressUriBody(resolver, uri, mime.toMediaType(), size, onProgress)
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", safeName, body)
            .build()
        return if (service == SERVICE_TMPFILES) {
            val req = Request.Builder().url("https://tmpfiles.org/api/v1/upload").post(multipart).build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val json = JSONObject(text)
                val raw = json.optJSONObject("data")?.optString("url").orEmpty()
                if (raw.isBlank()) error("tmpfiles: no url")
                // API returns https://tmpfiles.org/123/file.mp4; direct download link needs /dl/.
                val direct = raw.replace("tmpfiles.org/", "tmpfiles.org/dl/")
                UploadResult(direct, service)
            }
        } else {
            val req = Request.Builder().url("https://temp.sh/upload").post(multipart).build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val url = text.lines().firstOrNull { it.startsWith("http://") || it.startsWith("https://") }?.trim()
                    ?: error("temp.sh: no url")
                UploadResult(url, service)
            }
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
                    if (total > 0 && done - lastEmit > total / 100 || done - lastEmit > 512 * 1024) {
                        lastEmit = done
                        onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
                onProgress(1f)
            } ?: error("Cannot read file")
        }
    }
}
