package com.famo2004.hampardeh.ui.music

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.data.MediaFolders
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.theme.themeBackgroundBrush
import com.famo2004.hampardeh.ui.theme.themeGradient
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private data class Track(
    val uri: Uri,
    val key: String,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val bucket: String,
    val film: LibraryFilm?
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicScreen(@Suppress("UNUSED_PARAMETER") onOpenWatch: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) { if (!granted) runCatching { permLauncher.launch(permission) } }
    var name by remember { mutableStateOf(prefs.getString("display_name", "") ?: "") }
    var library by remember { mutableStateOf(FilmLibrary.list(context, MediaKind.MUSIC.key)) }
    var deviceSongs by remember { mutableStateOf<List<com.famo2004.hampardeh.data.DeviceMedia>>(emptyList()) }
    LaunchedEffect(granted) {
        if (granted) deviceSongs = withContext(Dispatchers.IO) { DeviceMediaStore.listAudio(context) }
    }
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(0) }
    var playlistOnly by remember { mutableStateOf(false) }
    var playlist by remember { mutableStateOf(runCatching { JSONObject(prefs.getString("wmt_playlist", "{}") ?: "{}") }.getOrDefault(JSONObject())) }
    var playCounts by remember { mutableStateOf(runCatching { JSONObject(prefs.getString("wmt_play_counts", "{}") ?: "{}") }.getOrDefault(JSONObject())) }
    var current by remember { mutableStateOf<Track?>(null) }
    var lyricsText by remember { mutableStateOf("") }
    var lyricsTitle by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var speedIdx by remember { mutableStateOf(0) }
    val speeds = listOf(1f, 1.5f, 2f, 3f, 0.5f)

    var folders by remember { mutableStateOf(MediaFolders.folders(context, MediaKind.MUSIC.key)) }
    var currentFolder by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showNewFolder by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }

    fun reloadFolders() {
        folders = MediaFolders.folders(context, MediaKind.MUSIC.key)
        if (currentFolder != null && currentFolder !in folders) currentFolder = null
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val added = withContext(Dispatchers.IO) { FilmLibrary.add(context, uri, kind = MediaKind.MUSIC.key) }
            library = withContext(Dispatchers.IO) { FilmLibrary.list(context, MediaKind.MUSIC.key) }
            if (added == null) Toast.makeText(context, R.string.library_add_failed, Toast.LENGTH_LONG).show()
        }
    }
    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (!text.isNullOrBlank()) { lyricsText = text.take(60000); lyricsTitle = uri.lastPathSegment ?: "" }
        }
    }
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) { val d = player.duration; duration = if (d == C.TIME_UNSET || d < 0) 0L else d }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LaunchedEffect(player) { while (true) { position = player.currentPosition.coerceAtLeast(0L); delay(400) } }

    val libraryTracks = library.map {
        val uri = Uri.fromFile(File(it.path))
        Track(uri, uri.toString(), it.name, it.size, 0L, it.addedAt, "کتابخانه", it)
    }
    val deviceTracks = deviceSongs.map {
        Track(it.uri, it.uri.toString(), it.name, it.size, it.durationMs, it.dateAdded, it.bucket, null)
    }
    val folderSet = currentFolder?.let { MediaFolders.itemsIn(context, MediaKind.MUSIC.key, it) }
    val baseTracks = (libraryTracks + deviceTracks).filter { t ->
        (folderSet == null || t.key in folderSet) &&
            (!playlistOnly || playlist.has(t.key)) &&
            (query.isBlank() || t.name.contains(query, true))
    }
    val tracks = when (sortMode) {
        1 -> baseTracks.sortedByDescending { it.dateAdded }
        2 -> baseTracks.sortedByDescending { playCounts.optInt(it.key, 0) }
        3 -> baseTracks.sortedByDescending { it.durationMs }
        4 -> baseTracks.sortedBy { it.bucket.lowercase() + "|" + it.name.lowercase() }
        else -> baseTracks.sortedBy { it.name.lowercase() }
    }
    val sortLabelRes = when (sortMode) {
        1 -> R.string.sort_date
        2 -> R.string.sort_most
        3 -> R.string.sort_duration
        4 -> R.string.sort_folder
        else -> R.string.sort_name
    }

    fun playTrack(t: Track) {
        current = t
        player.setMediaItem(MediaItem.fromUri(t.uri))
        player.prepare(); player.play(); player.setPlaybackSpeed(speeds[speedIdx])
        val n = playCounts.optInt(t.key, 0) + 1
        playCounts.put(t.key, n)
        prefs.edit().putString("wmt_play_counts", playCounts.toString()).apply()
    }

    fun toggleSelect(key: String) {
        selected = if (key in selected) selected - key else selected + key
    }

    fun savePlaylist() {
        prefs.edit().putString("wmt_playlist", playlist.toString()).apply()
        playlist = JSONObject(playlist.toString())
    }

    fun assignSelectedToFolder(folder: String) {
        MediaFolders.assign(context, MediaKind.MUSIC.key, selected, folder)
        reloadFolders()
        selected = emptySet()
        Toast.makeText(context, R.string.saved_to_folder, Toast.LENGTH_SHORT).show()
    }

    fun removeSelectedFromFolder() {
        val folder = currentFolder ?: return
        val inFolder = MediaFolders.itemsIn(context, MediaKind.MUSIC.key, folder)
        val remaining = inFolder - selected
        MediaFolders.remove(context, MediaKind.MUSIC.key, inFolder)
        if (remaining.isNotEmpty()) MediaFolders.assign(context, MediaKind.MUSIC.key, remaining, folder)
        reloadFolders()
        selected = emptySet()
    }

    fun deleteSelected() {
        val keys = selected
        keys.forEach { k -> playlist.remove(k) }
        savePlaylist()
        val films = (libraryTracks + deviceTracks).filter { it.key in keys }.mapNotNull { it.film }
        films.forEach { FilmLibrary.delete(context, it.id) }
        library = FilmLibrary.list(context, MediaKind.MUSIC.key)
        MediaFolders.remove(context, MediaKind.MUSIC.key, keys)
        if (current?.key in keys) { player.stop(); current = null }
        reloadFolders()
        selected = emptySet()
        deleteConfirm = false
    }

    val pageBrush = themeBackgroundBrush(1.6f)
    val gradient = themeGradient()
    Box(Modifier.fillMaxSize().background(pageBrush)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.music_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Upload, contentDescription = stringResource(R.string.music_add), tint = MaterialTheme.colorScheme.primary)
                }
            }
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(24); prefs.edit().putString("display_name", it.take(24)).apply() }, placeholder = { Text(stringResource(R.string.guest_name)) },
                label = { Text(stringResource(R.string.home_name_label)) },
                singleLine = true, shape = RoundedCornerShape(12.dp), colors = wmtFieldColors(), modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true, placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }, shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(), modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { sortMode = (sortMode + 1) % 5; selected = emptySet() }) {
                    Icon(Icons.Rounded.Sort, contentDescription = stringResource(R.string.video_sort_default), tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { playlistOnly = !playlistOnly }) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = stringResource(R.string.playlist), tint = if (playlistOnly) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.video_sort_label) + ": " + stringResource(sortLabelRes),
                    color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f)
                )
                if (playlistOnly) {
                    Text(stringResource(R.string.playlist), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                }
            }
            // Folders row (gallery-like categories; tap to enter)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FolderChip(text = stringResource(R.string.folder_all), selected = currentFolder == null, onClick = { currentFolder = null; selected = emptySet() })
                folders.forEach { f ->
                    FolderChip(text = f, selected = currentFolder == f, onClick = { currentFolder = if (currentFolder == f) null else f; selected = emptySet() })
                }
                FolderChip(text = "+ " + stringResource(R.string.folder_new), selected = false, onClick = { newFolderName = ""; showNewFolder = true })
            }
            if (selected.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.selected_count, selected.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { newFolderName = ""; showMoveFolder = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = stringResource(R.string.folder_move), tint = Color.White)
                        }
                        if (currentFolder != null) {
                            IconButton(onClick = { removeSelectedFromFolder() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.folder_remove), tint = Color.White)
                            }
                        }
                        IconButton(onClick = {
                            selected.forEach { k ->
                                val t = (libraryTracks + deviceTracks).firstOrNull { it.key == k }
                                if (playlist.has(k)) playlist.remove(k) else playlist.put(k, t?.name ?: k)
                            }
                            savePlaylist()
                        }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = stringResource(R.string.add_playlist), tint = Color.White)
                        }
                        if (selected.size == 1) {
                            val t = (libraryTracks + deviceTracks).firstOrNull { it.key == selected.first() }
                            if (t != null) {
                                IconButton(onClick = { transferTarget = TransferTarget(t.uri.toString(), t.name, MediaKind.MUSIC); selected = emptySet() }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
                                }
                            }
                            if (t?.film != null) {
                                IconButton(onClick = { renameTarget = t.film; renameDraft = t.film.name }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = Color.White)
                                }
                            }
                        }
                        val anyLibrary = selected.any { k -> libraryTracks.any { it.key == k } }
                        if (anyLibrary) {
                            IconButton(onClick = { deleteConfirm = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.library_delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        IconButton(onClick = { selected = emptySet() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.watch_cancel), tint = Color.White)
                        }
                    }
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (!granted && currentFolder == null) {
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.device_media_permission), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) { Text(stringResource(R.string.device_media_grant), color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                }
                items(tracks, key = { it.key }) { t ->
                    val isSelected = t.key in selected
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                            .border(
                                if (isSelected) 1.2.dp else 0.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .combinedClickable(
                                onClick = { if (selected.isEmpty()) playTrack(t) else toggleSelect(t.key) },
                                onLongClick = { toggleSelect(t.key) }
                            ).padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (selected.isEmpty()) playTrack(t) else toggleSelect(t.key) }, modifier = Modifier.size(34.dp)) {
                            Icon(if (current?.key == t.key && playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_local), tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = buildString {
                                append(t.bucket)
                                if (t.durationMs > 0L) append(" · ").append(com.famo2004.hampardeh.util.formatTimeMs(t.durationMs))
                            }
                            Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (playlist.has(t.key)) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = stringResource(R.string.playlist), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                item { Spacer(Modifier.height(6.dp)) }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        current?.let { t ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).align(Alignment.BottomCenter),
                shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), tonalElevation = 6.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t.name, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Slider(
                        value = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac -> if (duration > 0) player.seekTo((frac * duration).toLong()) },
                        enabled = duration > 0, modifier = Modifier.fillMaxWidth().height(24.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0L)) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.Replay10, contentDescription = null, tint = Color.White) }
                        Box(Modifier.size(40.dp).clip(CircleShape).background(gradient).clickable { if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() } }, contentAlignment = Alignment.Center) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                        }
                        IconButton(onClick = { player.seekTo((player.currentPosition + 10000).coerceAtMost(duration.coerceAtLeast(0L))) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.Forward10, contentDescription = null, tint = Color.White) }
                        TextButton(onClick = { speedIdx = (speedIdx + 1) % speeds.size; player.setPlaybackSpeed(speeds[speedIdx]) }) { Text(String.format("%.1fx", speeds[speedIdx]), color = Color.White, fontWeight = FontWeight.Bold) }
                        IconButton(onClick = { lyricsPicker.launch(arrayOf("*/*")) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.lyrics_pick), tint = MaterialTheme.colorScheme.primary) }
                        if (lyricsText.isNotBlank()) IconButton(onClick = { lyricsText = ""; lyricsTitle = "" }, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.lyrics_clear), tint = Color.White) }
                    }
                    if (lyricsText.isNotBlank()) {
                        Text(lyricsText, style = MaterialTheme.typography.bodySmall, color = Color.White, textAlign = TextAlign.Center, lineHeight = 20.sp, modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp))
                    }
                }
            }
        }
    }
    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.folder_new), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = wmtFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newFolderName.trim()
                    if (clean.isNotEmpty()) {
                        MediaFolders.createFolder(context, MediaKind.MUSIC.key, clean)
                        reloadFolders()
                        currentFolder = clean
                    }
                    showNewFolder = false
                }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (showMoveFolder) {
        AlertDialog(
            onDismissRequest = { showMoveFolder = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.folder_move), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    folders.forEach { f ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                assignSelectedToFolder(f)
                                showMoveFolder = false
                            }
                        ) {
                            Text(f, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it.take(40) },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.folder_new)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = wmtFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        val clean = newFolderName.trim()
                        if (clean.isNotEmpty()) assignSelectedToFolder(clean)
                        showMoveFolder = false
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.folder_move), color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = { TextButton(onClick = { showMoveFolder = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.library_delete), color = Color.White) },
            text = { Text(stringResource(R.string.library_multi_delete_confirm), color = Color.White) },
            confirmButton = { TextButton(onClick = { deleteSelected() }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleteConfirm = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
        )
    }
    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
    renameTarget?.let { target ->
        AlertDialog(onDismissRequest = { renameTarget = null }, shape = MaterialTheme.shapes.large, title = { Text(stringResource(R.string.rename_title), color = Color.White) }, text = {
            OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it.take(120) }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = wmtFieldColors(), modifier = Modifier.fillMaxWidth())
        }, confirmButton = {
            TextButton(onClick = {
                val c = renameDraft.trim(); if (c.isNotEmpty()) { FilmLibrary.rename(context, target.id, c); library = FilmLibrary.list(context, MediaKind.MUSIC.key) }
                renameTarget = null
                selected = emptySet()
            }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
        }, dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } })
    }
}

@Composable
private fun FolderChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.9f else 0.35f)),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
