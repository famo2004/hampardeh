package com.famo2004.hampardeh.ui.music

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MusicScreen(onOpenWatch: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    var name by remember { mutableStateOf(prefs.getString("display_name", "") ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var bothLocal by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }
    var library by remember { mutableStateOf(FilmLibrary.list(context, MediaKind.MUSIC.key)) }
    var current by remember { mutableStateOf<LibraryFilm?>(null) }
    var lyricsText by remember { mutableStateOf("") }
    var lyricsTitle by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val added = withContext(Dispatchers.IO) { FilmLibrary.add(context, uri, kind = MediaKind.MUSIC.key) }
                library = withContext(Dispatchers.IO) { FilmLibrary.list(context, MediaKind.MUSIC.key) }
                if (added == null) Toast.makeText(context, R.string.library_add_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                lyricsText = text.take(60000)
                lyricsTitle = uri.lastPathSegment ?: ""
            }
        }
    }
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                val d = player.duration
                duration = if (d == C.TIME_UNSET || d < 0) 0L else d
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            delay(400)
        }
    }
    fun playTrack(film: LibraryFilm) {
        current = film
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(film.path))))
        player.prepare()
        player.play()
    }
    fun hasName(): Boolean {
        if (name.trim().isEmpty()) { nameError = true; return false }
        prefs.edit().putString("display_name", name.trim()).apply()
        return true
    }
    val gradient = Brush.verticalGradient(listOf(Color(0xFF0B0B0D), Color(0xFF1A1610), Color(0xFF0B0B0D)))
    Box(Modifier.fillMaxSize().background(gradient)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(brandGradient()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF1A1205), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.music_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(24); nameError = false; prefs.edit().putString("display_name", name).apply() },
                placeholder = { Text(stringResource(R.string.guest_name)) },
                singleLine = true,
                isError = nameError,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { bothLocal = !bothLocal }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (bothLocal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bothLocal) Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF1A1205), modifier = Modifier.size(12.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_both_short), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MusicActionButton(
                            icon = Icons.Rounded.Add,
                            label = stringResource(R.string.music_room_create),
                            onClick = {
                                if (hasName()) onOpenWatch(
                                    WatchConfig(
                                        mode = WatchMode.ONLINE_HOST,
                                        roomCode = com.famo2004.hampardeh.net.RoomCodes.generate(),
                                        displayName = name.trim(),
                                        bothLocal = bothLocal,
                                        mediaKind = MediaKind.MUSIC
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MusicActionButton(
                            icon = Icons.Rounded.GroupAdd,
                            label = stringResource(R.string.music_room_join),
                            onClick = { if (hasName()) showJoin = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.music_library_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Upload, contentDescription = stringResource(R.string.music_add), tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (library.isEmpty()) {
                Text(
                    text = stringResource(R.string.library_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                library.forEach { film ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .clickable { playTrack(film) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { playTrack(film) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                if (current?.id == film.id && playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play_local),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(film.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatSize(film.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { renameTarget = film; renameDraft = film.name }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            FilmLibrary.delete(context, film.id)
                            library = FilmLibrary.list(context, MediaKind.MUSIC.key)
                            if (current?.id == film.id) { player.stop(); current = null }
                        }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.library_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            current?.let { film ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(film.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Slider(
                            value = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac -> if (duration > 0) player.seekTo((frac * duration).toLong()) },
                            enabled = duration > 0,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            IconButton(onClick = { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0L)) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = MaterialTheme.colorScheme.onSurface)
                            }
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(brandGradient())
                                    .clickable {
                                        if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(if (playing) R.string.watch_pause else R.string.watch_play),
                                    tint = Color(0xFF1A1205),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            IconButton(onClick = { player.seekTo((player.currentPosition + 10000).coerceAtMost(duration.coerceAtLeast(0L))) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { lyricsPicker.launch(arrayOf("*/*")) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.lyrics_pick), tint = MaterialTheme.colorScheme.primary)
                            }
                            if (lyricsText.isNotBlank()) {
                                IconButton(onClick = { lyricsText = ""; lyricsTitle = "" }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.lyrics_clear), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (lyricsText.isNotBlank()) {
                            Text(
                                text = lyricsText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                lineHeight = 26.sp,
                                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    if (showJoin) {
        var code by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showJoin = false },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.music_room_join)) },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(12); error = false },
                    singleLine = true,
                    placeholder = { Text("ABCD-EFGH") },
                    isError = error,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val normalized = com.famo2004.hampardeh.net.RoomCodes.normalize(code)
                    if (!com.famo2004.hampardeh.net.RoomCodes.isValid(normalized)) { error = true; return@TextButton }
                    showJoin = false
                    if (hasName()) onOpenWatch(
                        WatchConfig(
                            mode = WatchMode.ONLINE_GUEST,
                            roomCode = normalized,
                            displayName = name.trim(),
                            bothLocal = bothLocal,
                            mediaKind = MediaKind.MUSIC
                        )
                    )
                }) { Text(stringResource(R.string.dlg_join)) }
            },
            dismissButton = {
                TextButton(onClick = { showJoin = false }) { Text(stringResource(R.string.watch_cancel)) }
            }
        )
    }
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.rename_title)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(120) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.rename_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameDraft.trim()
                    if (clean.isNotEmpty()) {
                        FilmLibrary.rename(context, target.id, clean)
                        library = FilmLibrary.list(context, MediaKind.MUSIC.key)
                    }
                    renameTarget = null
                }) { Text(stringResource(R.string.watch_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel)) }
            }
        )
    }
}

@Composable
private fun MusicActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(brandGradient()).clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = Color(0xFF1A1205), modifier = Modifier.size(22.dp))
            Text(label, color = Color(0xFF1A1205), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatSize(bytes: Long): String =
    if (bytes <= 0) "" else if (bytes >= 1048576) String.format("%.1f MB", bytes / 1048576.0) else String.format("%.0f KB", bytes / 1024.0)
