package com.famo2004.hampardeh.ui.video

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.app.Activity
import android.graphics.Bitmap
import android.media.AudioManager
import android.graphics.SurfaceTexture
import android.media.ThumbnailUtils
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector
import com.famo2004.hampardeh.ui.components.TransferDialog
import com.famo2004.hampardeh.ui.components.TransferTarget
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.DeviceMedia
import com.famo2004.hampardeh.data.DeviceMediaStore
import com.famo2004.hampardeh.data.FilmLibrary
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.util.formatTimeMs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private data class PlayItem(val uri: Uri, val name: String)

private fun Context.activityOrNull(): Activity? { var c: Context = this; while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }; return null }

@Composable
fun VideoPlayerScreen(onOpenWatch: (WatchConfig) -> Unit = {}) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok }
    LaunchedEffect(Unit) {
        if (!granted) runCatching { permLauncher.launch(permission) }
    }
    var deviceVideos by remember { mutableStateOf<List<DeviceMedia>>(emptyList()) }
    var library by remember { mutableStateOf(FilmLibrary.list(context, "video")) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            deviceVideos = withContext(Dispatchers.IO) { DeviceMediaStore.listVideos(context) }
            loading = false
        }
    }
    var playingItem by remember { mutableStateOf<PlayItem?>(null) }
    var renameTarget by remember { mutableStateOf<LibraryFilm?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    var query by remember { mutableStateOf("") }
    var byName by remember { mutableStateOf(false) }
    val shownLibrary = if (byName) library.sortedBy { it.name.lowercase() } else library
    val shownVideos = if (byName) deviceVideos.sortedBy { it.name.lowercase() } else deviceVideos

    if (playingItem != null) {
        LocalVideoPlayer(
            item = playingItem!!,
            onBack = { playingItem = null },
            onTransfer = { transferTarget = TransferTarget(it.uri.toString(), it.name, MediaKind.VIDEO) }
        )
        if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
        return
    }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B0B0D), Color(0xFF18150F), Color(0xFF0B0B0D))))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(brandGradient()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = Color(0xFF1A1205), modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.video_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { byName = !byName }) {
                    Icon(Icons.Rounded.Speed, contentDescription = stringResource(if (byName) R.string.sort_name else R.string.sort_date), tint = if (byName) MaterialTheme.colorScheme.primary else Color.White)
                }
            }
            if (!granted) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.device_media_permission),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { runCatching { permLauncher.launch(permission) } }) {
                            Text(stringResource(R.string.device_media_grant))
                        }
                    }
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val visibleLibrary = shownLibrary.filter { query.isBlank() || it.name.contains(query, true) }
                val visibleVideos = shownVideos.filter { query.isBlank() || it.name.contains(query, true) }
                if (visibleLibrary.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.video_library_title)) }
                    items(visibleLibrary, key = { it.id }) { film ->
                        LibraryVideoRow(
                            film = film,
                            onPlay = { playingItem = PlayItem(Uri.fromFile(File(film.path)), film.name) },
                            onRename = {
                                renameTarget = film
                                renameDraft = film.name
                            },
                            onDelete = {
                                FilmLibrary.delete(context, film.id)
                                library = FilmLibrary.list(context, "video")
                            },
                            onTransfer = { transferTarget = TransferTarget(Uri.fromFile(File(film.path)).toString(), film.name, MediaKind.VIDEO) }
                        )
                    }
                }
                if (granted) {
                    item { SectionTitle(stringResource(R.string.device_media_title)) }
                    if (loading) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    } else if (visibleVideos.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.device_media_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else {
                        items(visibleVideos, key = { it.uri.toString() }) { media ->
                            DeviceVideoRow(media = media, onPlay = { playingItem = PlayItem(media.uri, media.name) }, onTransfer = { transferTarget = TransferTarget(media.uri.toString(), media.name, MediaKind.VIDEO) })
                        }
                    }
                }
                item { Spacer(Modifier.size(8.dp)) }
            }
        }
    }
    if (transferTarget != null) TransferDialog(transferTarget!!, onOpenWatch) { transferTarget = null }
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
                    if (clean.isNotEmpty()) FilmLibrary.rename(context, target.id, clean)
                    renameTarget = null
                    library = FilmLibrary.list(context, "video")
                }) { Text(stringResource(R.string.watch_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.watch_cancel)) }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun LibraryVideoRow(
    film: LibraryFilm,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onTransfer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPlay, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_local), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(film.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatSize(film.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onTransfer, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRename, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.rename), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.library_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun DeviceVideoRow(media: DeviceMedia, onPlay: () -> Unit, onTransfer: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f))
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(56.dp, 40.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onPlay), contentAlignment = Alignment.Center) {
            VideoThumb(media.uri)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(media.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = (if (media.durationMs > 0) formatTimeMs(media.durationMs) + " · " else "") + formatSize(media.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onTransfer, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LocalVideoPlayer(item: PlayItem, onBack: () -> Unit, onTransfer: (PlayItem) -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { view.context.activityOrNull() }
    var locked by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableStateOf(0) }
    val speeds = listOf(1f, 1.5f, 2f, 3f, 0.5f)
    var brightness by remember { mutableStateOf(1f) }
    var dragZone by remember { mutableStateOf(0) }
    val audio = remember(context) { context.getSystemService(AudioManager::class.java) }
    val player = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    DisposableEffect(player) {
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                val d = player.duration
                duration = if (d == C.TIME_UNSET || d < 0) 0L else d
            }
        }
        player.addListener(listener)
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
        onDispose {
            player.removeListener(listener)
            player.release()
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            delay(400)
        }
    }
    BackHandler { onBack() }
    val exo = player
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        detectTapGestures(onDoubleTap = { off -> player.seekTo((player.currentPosition + if (off.x > size.width / 2) 10000 else -10000).coerceIn(0L, duration.coerceAtLeast(0L))) })
    }.pointerInput(Unit) {
        var startVol = 0; var startBri = 1f
        detectDragGestures(
            onDragStart = { off ->
                dragZone = if (off.x > size.width / 2) 2 else 1
                if (dragZone == 2) startVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0 else startBri = brightness
            },
            onDrag = { change, drag ->
                change.consume()
                if (dragZone == 2) {
                    val am = audio
                    if (am != null) {
                        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val next = (startVol + (-drag.y / size.height * max).roundToInt()).coerceIn(0, max)
                        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                    }
                } else {
                    val next = (startBri + (-drag.y / size.height)).coerceIn(0.05f, 1f)
                    brightness = next
                    val act = activity
                    if (act != null) runCatching { val lp = act.window.attributes; lp.screenBrightness = next; act.window.attributes = lp }
                }
            }
        )
    }) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = exo
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { pv -> pv.player = exo },
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
            }
            Text(item.name, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconButton(onClick = { onTransfer(item) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.transfer_title), tint = Color.White)
            }
            IconButton(onClick = {
                val act = activity ?: return@IconButton
                locked = !locked
                runCatching { act.requestedOrientation = if (locked) ActivityInfo.SCREEN_ORIENTATION_LOCKED else ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR }
            }, modifier = Modifier.size(40.dp)) {
                Icon(if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = stringResource(if (locked) R.string.orientation_unlock else R.string.orientation_lock), tint = Color.White)
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(formatTimeMs(position), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac -> if (duration > 0) player.seekTo((frac * duration).toLong()) },
                        enabled = duration > 0,
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                    )
                    Text(formatTimeMs(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                IconButton(onClick = { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0L)) }) {
                    Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White)
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(brandGradient())
                        .clickable {
                            if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (playing) R.string.watch_pause else R.string.watch_play),
                        tint = Color(0xFF1A1205),
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { player.seekTo((player.currentPosition + 10000).coerceAtMost(duration.coerceAtLeast(0L))) }) {
                    Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White)
                }
                TextButton(onClick = {
                    speedIdx = (speedIdx + 1) % speeds.size
                    player.setPlaybackSpeed(speeds[speedIdx])
                }) { Text(String.format("%.1fx", speeds[speedIdx]), color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private fun formatSize(bytes: Long): String =
    if (bytes <= 0) "" else if (bytes >= 1048576) String.format("%.1f MB", bytes / 1048576.0) else String.format("%.0f KB", bytes / 1024.0)

@Composable
private fun VideoThumb(uri: Uri) {
    val context = LocalContext.current
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                if (uri.scheme == "content") {
                    context.contentResolver.loadThumbnail(uri, android.util.Size(160, 100), null)
                } else if (uri.scheme == "file") {
                    @Suppress("DEPRECATION")
                    ThumbnailUtils.createVideoThumbnail(uri.path ?: "", android.provider.MediaStore.Video.Thumbnails.MINI_KIND)
                } else null
            }.getOrNull()
        }
    }
    val b = bmp
    if (b != null) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
    } else {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
