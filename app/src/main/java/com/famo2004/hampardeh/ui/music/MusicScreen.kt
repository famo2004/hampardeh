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
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Brush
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
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private data class Track(val uri: Uri, val name: String, val size: Long, val bucket: String, val film: LibraryFilm?)

@Composable
fun MusicScreen(onOpenWatch: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) { if (!granted) runCatching { permLauncher.launch(permission) } }
    var name by remember { mutableStateOf(prefs.getString("display_name", "") ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var bothLocal by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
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
    val libraryTracks = library.map { Track(Uri.fromFile(File(it.path)), it.name, it.size, "کتابخانه", it) }
    val deviceTracks = deviceSongs.map { Track(it.uri, it.name, it.size, it.bucket, null) }
    val playlistNames = buildSet { playlist.keys().forEach { add(it) } }
    var tracks = (libraryTracks + deviceTracks).filter {
        (!playlistOnly || playlist.has(it.uri.toString())) && (query.isBlank() || it.name.contains(query, true))
    }
    tracks = when (sortMode) {
        1 -> tracks.reversed()
        2 -> tracks.sortedByDescending { playCounts.optInt(it.uri.toString(), 0) }
        3 -> tracks.sortedBy { it.bucket.lowercase() }
        else -> tracks.sortedBy { it.name.lowercase() }
    }
    fun playTrack(t: Track) {
        current = t
        player.setMediaItem(MediaItem.fromUri(t.uri))
        player.prepare(); player.play(); player.setPlaybackSpeed(speeds[speedIdx])
        val n = playCounts.optInt(t.uri.toString(), 0) + 1
        playCounts.put(t.uri.toString(), n)
        prefs.edit().putString("wmt_play_counts", playCounts.toString()).apply()
    }
    fun hasName(): Boolean { if (name.trim().isEmpty()) { nameError = true; return false }; prefs.edit().putString("display_name", name.trim()).apply(); return true }
    val gradient = Brush.verticalGradient(listOf(Color(0xFF070B18), Color(0xFF101A45), Color(0xFF070B18)))
    Box(Modifier.fillMaxSize().background(gradient)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(brandGradient()), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.music_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Upload, contentDescription = stringResource(R.string.music_add), tint = MaterialTheme.colorScheme.primary)
                }
            }
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(24); nameError = false }, placeholder = { Text(stringResource(R.string.guest_name)) },
                singleLine = true, isError = nameError, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).clickable {
                    if (hasName()) {
                        var code = RoomCodes.generate(); var guard = 0
                        while (com.famo2004.hampardeh.data.RoomHistory.isClosed(context, code) && guard < 50) { code = RoomCodes.generate(); guard++ }
                        onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_HOST, roomCode = code, displayName = name.trim(), bothLocal = bothLocal, mediaKind = MediaKind.MUSIC))
                    }
                }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Text(stringResource(R.string.music_room_create), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).clickable { if (hasName()) showJoin = true }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Text(stringResource(R.string.music_room_join), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true, placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { sortMode = (sortMode + 1) % 4 }) {
                    Icon(Icons.Rounded.Sort, contentDescription = stringResource(R.string.video_sort_default), tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { playlistOnly = !playlistOnly }) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = stringResource(R.string.playlist), tint = if (playlistOnly) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(when (sortMode) { 1 -> R.string.sort_date; 2 -> R.string.sort_most; 3 -> R.string.sort_folder; else -> R.string.sort_name }),
                    color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(if (bothLocal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                    Text(stringResource(R.string.home_both_short), color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.clickable { bothLocal = !bothLocal })
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (!granted) {
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.device_media_permission), color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) { Text(stringResource(R.string.device_media_grant), color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                }
                items(tracks, key = { it.uri.toString() + "|" + it.name }) { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .clickable { playTrack(t) }.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { playTrack(t) }, modifier = Modifier.size(34.dp)) {
                            Icon(if (current?.uri == t.uri && playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_local), tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.bucket, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = {
                            val k = t.uri.toString()
                            if (playlist.has(k)) playlist.remove(k) else playlist.put(k, t.name)
                            prefs.edit().putString("wmt_playlist", playlist.toString()).apply()
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_playlist), tint = if (playlist.has(t.uri.toString())) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { transferTarget = TransferTarget(t.uri.toString(), t.name, MediaKind.MUSIC) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                        }
                        if (t.film != null) {
                            IconButton(onClick = { renameTarget = t.film; renameDraft = t.film.name }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = {
                                FilmLibrary.delete(context, t.film.id); library = FilmLibrary.list(context, MediaKind.MUSIC.key)
                                if (current?.uri == t.uri) { player.stop(); current = null }
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.library_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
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
                    Box(Modifier.size(40.dp).clip(CircleShape).background(brandGradient()).clickable { if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() } }, contentAlignment = Alignment.Center) {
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
    if (showJoin) {
        var code by remember { mutableStateOf("") }; var error by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { showJoin = false }, shape = MaterialTheme.shapes.large, title = { Text(stringResource(R.string.music_room_join), color = Color.White) }, text = {
            OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(12); error = false }, singleLine = true, placeholder = { Text("ABCD-EFGH") }, isError = error, modifier = Modifier.fillMaxWidth())
        }, confirmButton = {
            TextButton(onClick = {
                val n = RoomCodes.normalize(code)
                if (!RoomCodes.isValid(n)) { error = true; return@TextButton }
                showJoin = false
                if (hasName()) onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_GUEST, roomCode = n, displayName = name.trim(), bothLocal = bothLocal, mediaKind = MediaKind.MUSIC))
            }) { Text(stringResource(R.string.dlg_join), color = MaterialTheme.colorScheme.primary) }
        }, dismissButton = { TextButton(onClick = { showJoin = false }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } })
    }
    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
    renameTarget?.let { target ->
        AlertDialog(onDismissRequest = { renameTarget = null }, shape = MaterialTheme.shapes.large, title = { Text(stringResource(R.string.rename_title), color = Color.White) }, text = {
            OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it.take(120) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }, confirmButton = {
            TextButton(onClick = {
                val c = renameDraft.trim(); if (c.isNotEmpty()) { FilmLibrary.rename(context, target.id, c); library = FilmLibrary.list(context, MediaKind.MUSIC.key) }
                renameTarget = null
            }) { Text(stringResource(R.string.watch_ok), color = MaterialTheme.colorScheme.primary) }
        }, dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel), color = Color.White) } })
    }
}
