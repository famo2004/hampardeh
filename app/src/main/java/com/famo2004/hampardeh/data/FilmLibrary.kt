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
    val addedAt: Long
)

/** Films copied into the app's private storage so they stay available for later sessions. */
object FilmLibrary {
    private const val META = "films.json"

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, "films").apply { mkdirs() }
    private fun metaFile(context: Context): File = File(context.applicationContext.filesDir, META)

    fun list(context: Context): List<LibraryFilm> {
        return try {
            val f = metaFile(context)
            if (!f.exists()) return emptyList()
            val arr = JSONArray(f.readText())
            val out = ArrayList<LibraryFilm>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val film = LibraryFilm(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    path = o.optString("path"),
                    size = o.optLong("size"),
                    mime = o.optString("mime", "video/mp4"),
                    addedAt = o.optLong("addedAt")
                )
                if (film.id.isNotEmpty() && File(film.path).exists()) out.add(film)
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
            )
        }
        runCatching { metaFile(context).writeText(arr.toString()) }
    }

    fun add(context: Context, uri: Uri, displayName: String? = null): LibraryFilm? {
        return try {
            val resolver = context.applicationContext.contentResolver
            var name = displayName
            val mime = resolver.getType(uri) ?: "video/mp4"
            if (name.isNullOrBlank()) {
                runCatching {
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0)
                    }
                }
            }
            val safeName = (name ?: "video.mp4").substringAfterLast('/').ifBlank { "video.mp4" }
            val ext = safeName.substringAfterLast('.', "mp4").lowercase().filter { it.isLetterOrDigit() }.take(5).ifBlank { "mp4" }
            val id = UUID.randomUUID().toString().replace("-", "").take(12)
            val dest = File(dir(context), "$id.$ext")
            val input = resolver.openInputStream(uri) ?: return null
            input.use { inp ->
                dest.outputStream().use { out -> inp.copyTo(out, 128 * 1024) }
            }
            val film = LibraryFilm(id, safeName, dest.absolutePath, dest.length(), mime, System.currentTimeMillis())
            save(context, list(context) + film)
            film
        } catch (_: Exception) {
            null
        }
    }

    fun delete(context: Context, id: String) {
        val films = list(context)
        films.firstOrNull { it.id == id }?.let { runCatching { File(it.path).delete() } }
        save(context, films.filter { it.id != id })
    }
}
