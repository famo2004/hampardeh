package com.famo2004.hampardeh.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class DeviceMedia(
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val size: Long,
    val mime: String,
    val bucket: String = "",
    val dateAdded: Long = 0L
)

/** Lists videos or audio files stored on the phone through MediaStore. */
object DeviceMediaStore {
    fun listVideos(context: Context, limit: Int = 300): List<DeviceMedia> = query(
        context = context,
        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        fallbackMime = "video/mp4",
        limit = limit
    )

    fun listAudio(context: Context, limit: Int = 300): List<DeviceMedia> = query(
        context = context,
        collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        fallbackMime = "audio/mpeg",
        limit = limit
    )

    private fun query(context: Context, collection: Uri, fallbackMime: String, limit: Int): List<DeviceMedia> {
        val out = ArrayList<DeviceMedia>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DATE_ADDED
        )
        val sort = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        runCatching {
            context.applicationContext.contentResolver.query(collection, projection, null, null, sort)?.use { c ->
                val idIdx = c.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val mimeIdx = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val durIdx = c.getColumnIndex(MediaStore.MediaColumns.DURATION)
                val bucketIdx = runCatching { c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) }.getOrDefault(-1)
                val dateIdx = runCatching { c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED) }.getOrDefault(-1)
                while (c.moveToNext() && out.size < limit) {
                    if (idIdx < 0) continue
                    val id = c.getLong(idIdx)
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    if (name.isNullOrBlank()) continue
                    val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                    if (size <= 0L) continue
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx) ?: fallbackMime else fallbackMime
                    val dur = if (durIdx >= 0) c.getLong(durIdx) else 0L
                    val bucket = if (bucketIdx >= 0) c.getString(bucketIdx) ?: "" else ""
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) else 0L
                    val uri = ContentUris.withAppendedId(collection, id)
                    out.add(DeviceMedia(uri, name, dur, size, mime, bucket.trim('/').ifBlank { "Media" }, date))
                }
            }
        }
        return out
    }
}
