package com.famo2004.hampardeh.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LibraryFilm(
    val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val mime: String,
    val addedAt: Long,
    val kind: String = "video"
)

/** Media copied into the app's private storage so it stays available for later sessions. */
object FilmLibrary {
    private const val META = "films.json"

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, "films").apply { mkdirs() }
    private fun metaFile(context: Context): File = File(context.applicationContext.filesDir, META)

    fun list(context: Context, kind: String? = null): List<LibraryFilm> {
        return try {
            val f = metaFile(context)
            if (!f.exists()) return emptyList()
            val arr = JSONArray(f.readText())
            val out = ArrayList<LibraryFilm>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val item = LibraryFilm(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    path = o.optString("path"),
                    size = o.optLong("size"),
                    mime = o.optString("mime", "video/mp4"),
                    addedAt = o.optLong("addedAt"),
                    kind = o.optString("kind", "video").ifBlank { "video" }
                )
                if (kind != null && item.kind != kind) continue
                if (item.id.isNotEmpty() && File(item.path).exists()) out.add(item)
            }
            out.sortedByDescending { it.addedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, films: List<LibraryFilm>) {
        val arr = JSONArray()
        for (f in films) {
            arr.put(
                JSONObject().put("id", f.id).put("name", f.name).put("path", f.path)
                    .put("size", f.size).put("mime", f.mime).put("addedAt", f.addedAt)
                    .put("kind", f.kind)
            )
        }
        runCatching { metaFile(context).writeText(arr.toString()) }
    }

    fun add(context: Context, uri: Uri, displayName: String? = null, kind: String = "video"): LibraryFilm? {
        return try {
            val resolver = context.applicationContext.contentResolver
            var name = displayName
            val fallbackMime = if (kind == "music") "audio/mpeg" else "video/mp4"
            val mime = resolver.getType(uri) ?: fallbackMime
            if (name.isNullOrBlank()) {
                runCatching {
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0)
                    }
                }
            }
            val fallbackName = if (kind == "music") "music.mp3" else "video.mp4"
            val safeName = (name ?: fallbackName).substringAfterLast('/').ifBlank { fallbackName }
            val ext = safeName.substringAfterLast('.', "mp4").lowercase().filter { it.isLetterOrDigit() }.take(5).ifBlank { "mp4" }
            val id = UUID.randomUUID().toString().replace("-", "").take(12)
            val dest = File(dir(context), "$id.$ext")
            val input = resolver.openInputStream(uri) ?: return null
            input.use { inp ->
                dest.outputStream().use { out -> inp.copyTo(out, 128 * 1024) }
            }
            val film = LibraryFilm(id, safeName, dest.absolutePath, dest.length(), mime, System.currentTimeMillis(), kind)
            save(context, list(context) + film)
            film
        } catch (_: Exception) {
            null
        }
    }

    fun rename(context: Context, id: String, newName: String): Boolean {
        val clean = newName.trim().substringAfterLast('/').take(120)
        if (clean.isEmpty()) return false
        val all = list(context)
        val target = all.firstOrNull { it.id == id } ?: return false
        val oldExt = target.name.substringAfterLast('.', "").let { if (it.isEmpty() || it.length > 6) "" else ".$it" }
        val hasExt = clean.substringAfterLast('.', "").let { it.isNotEmpty() && it.length <= 6 }
        val finalName = if (hasExt || oldExt.isEmpty()) clean else clean + oldExt
        val updated = all.map { if (it.id == id) it.copy(name = finalName) else it }
        save(context, updated)
        return true
    }

    fun delete(context: Context, id: String) {
        val films = list(context)
        films.firstOrNull { it.id == id }?.let { runCatching { File(it.path).delete() } }
        save(context, films.filter { it.id != id })
    }
}
