package com.famo2004.hampardeh.ui.watch

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import android.net.Uri
import android.provider.OpenableColumns
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.LibraryFilm
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.net.FileUploader
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.screenshare.ScreenShareService
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.util.formatTimeMs
import com.famo2004.hampardeh.util.parseTimestampToMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class GestureKind { Volume, Brightness, Seek }
private data class GestureHud(
    val kind: GestureKind,
    val value: Float = 0f,
    val text: String? = null,
    val subtext: String? = null,
    val positive: Boolean = true
)

// Overlay lane line model for live comments.
private data class LaneLine(val id: Long, val sender: String, val text: String)
private data class ReactionFloat(val id: Long, val emoji: String, val sender: String)

@Composable
fun WatchScreen(vm: WatchViewModel, onLeave: () -> Unit, onMinimize: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var inPip by remember { mutableStateOf(false) }
    DisposableEffect(activity) {
        val mainAct = activity as? com.famo2004.hampardeh.MainActivity
        if (mainAct != null) {
            mainAct.onPipChanged = { inPip = it }
            mainAct.onUserLeave = {
                runCatching {
                    if (Build.VERSION.SDK_INT >= 31) {
                        val params = PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(16, 9))
                            .setAutoEnterEnabled(true)
                            .build()
                        mainAct.setPictureInPictureParams(params)
                    }
                    mainAct.enterPictureInPictureMode()
                }.isSuccess
            }
        }
        onDispose {
            if (mainAct != null) {
                mainAct.onUserLeave = null
                mainAct.onPipChanged = null
            }
        }
    }
    if (!vm.isHost && !ui.approved) {
        BackHandler { onLeave() }
        WaitingApprovalScreen(ui = ui, config = vm.config, onLeave = onLeave)
        return
    }
    val clipboard = LocalClipboardManager.current
    val mode = vm.config.mode
    val onlineMode = mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var controlsVisible by remember { mutableStateOf(!ui.hasSource) }
    var composerOpen by remember { mutableStateOf(false) }
    var composerFocused by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var lastLocalSendAt by remember { mutableStateOf(0L) }
    var laneLines by remember { mutableStateOf(listOf<LaneLine>()) }
    var laneSeenId by remember { mutableStateOf(ui.messages.lastOrNull()?.id ?: 0L) }
    var reactionFloats by remember { mutableStateOf(listOf<ReactionFloat>()) }
    var reactionSeenId by remember { mutableStateOf(ui.reactions.lastOrNull()?.id ?: 0L) }
    val laneScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val composerFocus = remember { FocusRequester() }
    val maxLaneLines = if (isLandscape) 3 else 4
    val emojiByKey = remember { WMT_REACTIONS.toMap() }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var pendingPickForLibrary by remember { mutableStateOf(false) }
    var pendingPickForUpload by remember { mutableStateOf(false) }
    var uploadUri by remember { mutableStateOf<Uri?>(null) }
    var uploadName by remember { mutableStateOf("film.mp4") }
    var moreExpanded by remember { mutableStateOf(false) }
    var pendingDismissed by remember { mutableStateOf(false) }
    var hud by remember { mutableStateOf<GestureHud?>(null) }
    var brightnessValue by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(inPip) {
        if (inPip) controlsVisible = false
    }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    val openComposer: () -> Unit = {
        if (!composerOpen) {
            controlsVisible = false
            composerOpen = true
            vm.beginChatComposer()
        }
    }
    val closeComposer: () -> Unit = {
        if (composerOpen) {
            vm.stopTyping()
            composerOpen = false
            composerFocused = false
            keyboardController?.hide()
            focusManager.clearFocus()
            vm.endChatComposer()
        }
    }
    val updateDraft: (String) -> Unit = { next ->
        if (next.length <= 500) {
            draft = next
            if (next.isNotEmpty()) vm.notifyTyping() else vm.stopTyping()
        }
    }
    val sendDraft: () -> Unit = {
        val text = draft.trim()
        val now = SystemClock.elapsedRealtime()
        if (text.isNotEmpty() && now - lastLocalSendAt > 450) {
            lastLocalSendAt = now
            vm.sendChat(text.take(500))
            draft = ""
            vm.stopTyping()
            composerOpen = false
            composerFocused = false
            keyboardController?.hide()
            focusManager.clearFocus()
            vm.endChatComposer()
        }
    }
    LaunchedEffect(composerOpen) {
        if (composerOpen) {
            delay(90)
            runCatching { composerFocus.requestFocus() }
            keyboardController?.show()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (pendingPickForLibrary) {
                pendingPickForLibrary = false
                vm.addFilmToLibraryAndUse(uri)
            } else if (pendingPickForUpload) {
                pendingPickForUpload = false
                uploadUri = uri
                uploadName = queryDisplayName(context, uri) ?: (uri.lastPathSegment ?: "film.mp4")
                showUploadDialog = true
            } else {
                vm.onLocalFilePicked(uri)
            }
        }
    }
    val launchFilePicker: () -> Unit = { picker.launch(arrayOf("video/*")) }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "subtitle.srt"
            vm.addExternalSubtitle(uri, name)
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setMicOn(true)
        else Toast.makeText(context, R.string.voice_mic_denied, Toast.LENGTH_LONG).show()
    }
    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            runCatching { ScreenShareService.start(context, result.resultCode, data) }
                .onFailure { Toast.makeText(context, R.string.share_screen_error, Toast.LENGTH_LONG).show() }
        }
    }

    val startMic: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            vm.setMicOn(true)
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val toggleMic: () -> Unit = {
        val micOn = ui.participants.firstOrNull { it.isMe }?.micOn == true
        if (micOn) vm.setMicOn(false) else startMic()
    }
    val startScreenShare: () -> Unit = {
        if (ui.screenShare != null) {
            toast(context.getString(R.string.share_screen_busy))
        } else if (!ui.iAmSharingScreen) {
            val mpm = context.getSystemService(MediaProjectionManager::class.java)
            if (mpm != null) {
                runCatching { projectionLauncher.launch(mpm.createScreenCaptureIntent()) }
                    .onFailure { toast(context.getString(R.string.share_screen_error)) }
            }
        }
    }
    val stopScreenShare: () -> Unit = { ScreenShareService.stop(context) }
    val pickSource: () -> Unit = { showSourceDialog = true }
    val copyCode: () -> Unit = {
        clipboard.setText(AnnotatedString(RoomCodes.pretty(vm.config.roomCode)))
        toast(context.getString(R.string.watch_copied))
    }
    val copyText: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        toast(context.getString(R.string.watch_copied))
    }
    val shareCode: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.watch_share_text, RoomCodes.pretty(vm.config.roomCode)))
        }
        val chooser = Intent.createChooser(send, null)
        if (activity != null) {
            runCatching { activity.startActivity(chooser) }
        } else {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(chooser) }
        }
    }

    val rotateScreen: () -> Unit = {
        val act = activity
        if (act != null) {
            val landscape = act.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            act.requestedOrientation = if (landscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
    }
    // New messages shoot up into the live lane and stay in the Hall history.
    LaunchedEffect(ui.messages.map { it.id }) {
        val fresh = ui.messages.filter { it.id > laneSeenId }
        if (fresh.isNotEmpty()) {
            laneSeenId = fresh.last().id
            fresh.forEach { msg ->
                val line = LaneLine(msg.id, msg.senderName, msg.text)
                laneLines = (laneLines + line).takeLast(10)
            }
        }
    }
    // Live emoji reactions float on the opposite side of the film and fade away.
    LaunchedEffect(ui.reactions.map { it.id }) {
        val fresh = ui.reactions.filter { it.id > reactionSeenId }
        if (fresh.isNotEmpty()) {
            reactionSeenId = fresh.last().id
            fresh.forEach { r ->
                val emoji = emojiByKey[r.emojiKey] ?: return@forEach
                reactionFloats = (reactionFloats + ReactionFloat(r.id, emoji, r.senderName)).takeLast(10)
            }
        }
    }
    BackHandler(enabled = !inPip) {
        if (composerOpen) {
            closeComposer()
        } else if (controlsVisible) {
            controlsVisible = false
        } else {
            onMinimize()
        }
    }
    LaunchedEffect(ui.roomClosed) {
        if (ui.roomClosed) {
            toast(context.getString(R.string.room_closed_text))
            delay(700)
            onLeave()
        }
    }
    LaunchedEffect(ui.kicked) {
        if (ui.kicked) {
            toast(context.getString(R.string.kicked_text))
            delay(700)
            onLeave()
        }
    }
    LaunchedEffect(ui.isPlaying, controlsVisible, composerOpen, ui.screenShare != null) {
        if (ui.hasSource && controlsVisible && !composerOpen && ui.screenShare == null) {
            delay(4000)
            controlsVisible = false
        }
    }
    LaunchedEffect(ui.screenShare != null) {
        if (ui.screenShare != null) controlsVisible = true
    }
    LaunchedEffect(hud) {
        if (hud != null) {
            delay(1300)
            hud = null
        }
    }
    LaunchedEffect(ui.roomFull) {
        if (ui.roomFull) controlsVisible = true
    }
    LaunchedEffect(ui.pendingGuests.map { it.id }) {
        if (ui.pendingGuests.isNotEmpty()) pendingDismissed = false
    }
    DisposableEffect(Unit) {
        onDispose {
            val act = activity ?: return@onDispose
            runCatching {
                val lp = act.window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp
            }
        }
    }

    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    var dragVolumeStart by remember { mutableStateOf(0) }
    var dragBrightnessStart by remember { mutableStateOf(0f) }
    val beginVertical: (Int) -> Unit = { zone ->
        if (zone == 2) {
            dragVolumeStart = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        } else if (zone == 1) {
            if (brightnessValue < 0f) {
                val sys = runCatching {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
                }.getOrDefault(128) / 255f
                brightnessValue = sys.coerceIn(0.02f, 1f)
            }
            dragBrightnessStart = brightnessValue
        }
    }
    val applyVertical: (Int, Float) -> Unit = { zone, delta ->
        if (zone == 2) {
            val am = audioManager
            if (am != null) {
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val next = (dragVolumeStart + delta * max).roundToInt().coerceIn(0, max)
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
                hud = GestureHud(GestureKind.Volume, next.toFloat() / max.toFloat())
            }
        } else if (zone == 1) {
            val act = activity
            if (act != null) {
                val next = (dragBrightnessStart + delta).coerceIn(0.02f, 1f)
                brightnessValue = next
                runCatching {
                    val lp = act.window.attributes
                    lp.screenBrightness = next
                    act.window.attributes = lp
                }
                hud = GestureHud(GestureKind.Brightness, next)
            }
        }
    }

    val activeShare = ui.screenShare
    val splitPortraitChat = composerOpen && !isLandscape && !inPip
    val portraitRailBottom by animateDpAsState(
        targetValue = if (controlsVisible) 132.dp else 18.dp,
        label = "portraitRailBottom"
    )
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (splitPortraitChat) Modifier.imePadding() else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .then(
                        if (splitPortraitChat) Modifier.fillMaxWidth().weight(0.44f)
                        else Modifier.fillMaxSize()
                    )
                    .testTag(TestTags.WATCH_SCREEN)
            ) {
        // 1. Main content
        when {
            activeShare != null && ui.jpegShare != null -> Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Image(
                    bitmap = ui.jpegShare!!.asImageBitmap(),
                    contentDescription = stringResource(R.string.share_screen),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp)
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ScreenShare, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.share_screen_active_by, activeShare.senderName), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
            activeShare != null -> RemoteScreenLayer(vm, activeShare, Modifier.fillMaxSize())
            ui.hasSource -> AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = vm.player
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { pv ->
                    // Subtitle text is drawn by our own rounded, stroke-free Compose overlay (using onCues).
                    val sv = pv.subtitleView
                    if (sv != null) sv.visibility = android.view.View.GONE
                },
                modifier = Modifier.fillMaxSize()
            )
            else -> EmptyRoomLayer(ui, vm, pickSource, copyCode, shareCode, copyText, Modifier.fillMaxSize())
        }

        // 2. Player error card
        if (ui.hasSource && ui.playbackError && activeShare == null) {
            Surface(
                color = Color.Black.copy(alpha = 0.86f),
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.Center).padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(30.dp))
                    Text(
                        text = stringResource(R.string.watch_error_playback),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.watch_error_playback_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = vm::retryPlayback,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                    ) {
                        Text(stringResource(R.string.watch_retry_playback))
                    }
                }
            }
        }

        // 3. Gesture layer over the film
        if (!inPip && ui.hasSource && activeShare == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .videoGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTapLeft = { vm.skipBy(-10_000L) },
                        onDoubleTapRight = { vm.skipBy(10_000L) },
                        onVerticalStart = beginVertical,
                        onVerticalDrag = applyVertical,
                        onSeekStart = { vm.player.currentPosition.coerceAtLeast(0L) },
                        onSeekDrag = { startPos, fraction ->
                            val dur = ui.durationMs.coerceAtLeast(0L)
                            val windowMs = if (dur > 0) (dur * 0.25f).coerceIn(60_000f, 300_000f) else 120_000f
                            var target = startPos + (fraction * windowMs).toLong()
                            target = if (dur > 0) target.coerceIn(0L, dur) else target.coerceAtLeast(0L)
                            val delta = target - startPos
                            hud = GestureHud(
                                kind = GestureKind.Seek,
                                text = formatTimeMs(target),
                                subtext = (if (delta >= 0) "+" else "-") + formatTimeMs(kotlin.math.abs(delta)),
                                positive = delta >= 0
                            )
                            target
                        },
                        onSeekEnd = { target -> vm.seekToPosition(target) }
                    )
            )
        }

        // 3b. Custom subtitle overlay: rounded corners, no stroke, opacity only on background.
        if (!inPip && ui.hasSource && activeShare == null && ui.cueText.isNotBlank() && !ui.subtitlesOff) {
            val baseBg = ui.subtitleBgArgb
            val baseAlpha = android.graphics.Color.alpha(baseBg)
            val finalAlpha = ((baseAlpha / 255f) * ui.subtitleOpacity * 255f).toInt().coerceIn(0, 255)
            val bgColor = android.graphics.Color.argb(
                finalAlpha,
                android.graphics.Color.red(baseBg),
                android.graphics.Color.green(baseBg),
                android.graphics.Color.blue(baseBg)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 86.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(bgColor)
                ) {
                    Text(
                        text = ui.cueText,
                        color = Color(ui.subtitleTextArgb),
                        fontSize = ui.subtitleSizeSp.sp,
                        fontWeight = if (ui.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3c. Live overlay lane (no backgrounds, lower third): holds 5 s then drifts away like smoke.
        if (!inPip && activeShare == null && laneLines.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.86f)
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        bottom = when {
                            splitPortraitChat -> 8.dp
                            controlsVisible -> 148.dp
                            else -> 22.dp
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                laneLines.takeLast(if (splitPortraitChat) 2 else maxLaneLines).forEach { line ->
                    LaneMessageLine(
                        line = line,
                        onExpired = { id -> laneLines = laneLines.filterNot { it.id == id } }
                    )
                }
            }
        }

        // 3d. Floating emoji reactions on the opposite side (right), fade after ~2-3 s.
        if (!inPip && activeShare == null && reactionFloats.isNotEmpty()) {
            val reactionModifier = if (isLandscape) {
                Modifier.align(AbsoluteAlignment.CenterRight).padding(end = 62.dp, top = 46.dp)
            } else {
                Modifier.align(Alignment.BottomEnd).padding(
                    end = 14.dp,
                    bottom = when {
                        splitPortraitChat -> 8.dp
                        controlsVisible -> 138.dp
                        else -> 74.dp
                    }
                )
            }
            ReactionLane(
                reactions = reactionFloats,
                onExpired = { id -> reactionFloats = reactionFloats.filterNot { it.id == id } },
                modifier = reactionModifier
            )
        }

        // 4. Top overlay (revealed by tap, auto-hides after 4s)
        FadeVisibility(
            visible = !inPip && (controlsVisible || activeShare != null || !ui.hasSource),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TopOverlay(
                ui = ui,
                vm = vm,
                moreExpanded = moreExpanded,
                onMoreExpandedChange = { moreExpanded = it },
                onBack = onMinimize,
                onOpenVoice = onMinimize,
                onCopyCode = copyCode,
                onCopyText = copyText,
                onPickSource = pickSource,
                onJumpTime = { showTimeDialog = true },
                onToggleMic = toggleMic,
                onOpenSubtitles = { showSubtitleDialog = true },
                onShareScreen = startScreenShare,
                onStopShare = stopScreenShare,
                onRetryConnection = vm::retryConnection,
                onCloseRoom = vm::closeRoomForAll,
                onLeave = onLeave
            )
        }

        // 5. Bottom playback controls (the message box was replaced by the emoji/chat rail)
        FadeVisibility(
            visible = !inPip && !splitPortraitChat && (controlsVisible || !ui.hasSource),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (ui.hasSource && activeShare == null) {
                    BottomControls(
                        ui = ui,
                        onToggle = vm::togglePlay,
                        onSeek = vm::seekToPosition,
                        onSkip = vm::skipBy,
                        onJumpTime = { showTimeDialog = true },
                        onRotate = rotateScreen
                    )
                }
            }
        }

        // 5b. Message + emoji rail: vertical above-right in landscape, horizontal in portrait.
        if (!inPip && ui.hasSource && activeShare == null && !splitPortraitChat && !composerOpen) {
            if (isLandscape) {
                EmojiChatRail(
                    vertical = true,
                    unread = ui.unreadCount,
                    onOpenChat = openComposer,
                    onEmoji = { key -> vm.sendReaction(key) },
                    modifier = Modifier.align(AbsoluteAlignment.CenterRight).padding(end = 8.dp)
                )
            } else {
                EmojiChatRail(
                    vertical = false,
                    unread = ui.unreadCount,
                    onOpenChat = openComposer,
                    onEmoji = { key -> vm.sendReaction(key) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = portraitRailBottom)
                )
            }
        }

        // 6. Gesture HUD
        if (!inPip) hud?.let {
            GestureHudView(it, Modifier.align(Alignment.Center))
        }

            }

            // Portrait: when composing, the video shrinks up and the lower half becomes the chat panel.
            if (splitPortraitChat) {
                ChatSplitPanel(
                    ui = ui,
                    draft = draft,
                    onDraftChange = updateDraft,
                    onSend = sendDraft,
                    onClose = closeComposer,
                    focusRequester = composerFocus,
                    onFocusChanged = { composerFocused = it },
                    modifier = Modifier.fillMaxWidth().weight(0.56f)
                )
            }
        }

        // Landscape: compact inline composer on the right side, lifted above the system keyboard.
        if (!inPip && isLandscape && composerOpen && !splitPortraitChat) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .imePadding()
                    .padding(end = 10.dp, bottom = 14.dp)
                    .widthIn(min = 240.dp, max = 340.dp)
            ) {
                ChatInputRow(
                    draft = draft,
                    onDraftChange = updateDraft,
                    onSend = sendDraft,
                    onFocusChanged = { composerFocused = it },
                    focusRequester = composerFocus,
                    onClose = closeComposer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // 6b. Prominent typing banner at the top (visible even when controls/chat are closed)
        AnimatedVisibility(
            visible = !inPip && ui.typingNames.isNotEmpty(),
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 12.dp, end = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF7C3AED).copy(alpha = 0.94f),
                contentColor = Color.White,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.drawer_typing, ui.typingNames.joinToString("، ")),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 8. Room-full dialog
        if (ui.roomFull) {
            AlertDialog(
                onDismissRequest = onLeave,
                shape = MaterialTheme.shapes.large,
                title = { Text(stringResource(R.string.room_full_title)) },
                text = { Text(stringResource(R.string.room_full_text)) },
                confirmButton = {
                    TextButton(onClick = onLeave) { Text(stringResource(R.string.room_full_ok)) }
                }
            )
        }
    }

    if (showSourceDialog) {
        SourceDialog(
            ui = ui,
            mode = mode,
            onDismiss = { showSourceDialog = false },
            onPickUrl = {
                showSourceDialog = false
                showUrlDialog = true
            },
            onAddToLibrary = {
                showSourceDialog = false
                pendingPickForLibrary = true
                picker.launch(arrayOf("video/*"))
            },
            onUseLibrary = { film ->
                showSourceDialog = false
                vm.useLibraryFilm(film)
            },
            onDeleteLibrary = { film -> vm.deleteLibraryFilm(film) },
            onUpload = {
                showSourceDialog = false
                vm.clearUploadResult()
                showUploadDialog = true
            }
        )
    }
    if (showUploadDialog) {
        UploadDialog(
            ui = ui,
            fileName = if (uploadUri != null) uploadName else null,
            onPickFile = {
                pendingPickForUpload = true
                picker.launch(arrayOf("video/*"))
            },
            onStart = {
                val u = uploadUri
                if (u != null) vm.uploadFilmAndSetSource(u, uploadName, FileUploader.SERVICE)
            },
            onCopy = { url -> copyText(url) },
            onDismiss = { showUploadDialog = false }
        )
    }
    if (showSubtitleDialog) {
        SubtitleDialog(
            ui = ui,
            hasSource = ui.hasSource,
            onDismiss = { showSubtitleDialog = false },
            onOff = vm::turnSubtitlesOff,
            onAuto = vm::enableSubtitlesAuto,
            onSelect = { idx -> vm.selectSubtitleTrack(idx) },
            onAddFile = { subtitlePicker.launch(arrayOf("*/*")) },
            onRemoveExternal = vm::removeExternalSubtitle,
            onSetSize = vm::setSubtitleSize,
            onSetBg = vm::setSubtitleBg,
            onSetOpacity = vm::setSubtitleOpacity,
            onSetTextColor = vm::setSubtitleTextColor,
            onSetBold = vm::setSubtitleBold
        )
    }
    if (showUrlDialog) {
        UrlDialog(
            onDismiss = { showUrlDialog = false },
            onConfirm = { url ->
                showUrlDialog = false
                vm.setUrlSource(url)
            }
        )
    }
    if (showTimeDialog) {
        TimeJumpDialog(
            durationMs = ui.durationMs,
            onDismiss = { showTimeDialog = false },
            onJump = { ms ->
                showTimeDialog = false
                vm.seekToPosition(ms)
            }
        )
    }
    if (vm.isHost && ui.pendingGuests.isNotEmpty() && !pendingDismissed) {
        PendingGuestsDialog(
            guests = ui.pendingGuests,
            onAllow = vm::approveGuest,
            onReject = vm::rejectGuest,
            onClose = { pendingDismissed = true }
        )
    }
}

@Composable
private fun FadeVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
private fun EmojiChatRail(
    vertical: Boolean,
    unread: Int,
    onOpenChat: () -> Unit,
    onEmoji: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emojiButtons: @Composable () -> Unit = {
        WMT_REACTIONS.forEach { (key, emoji) ->
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onEmoji(key) }
                    .testTag("reaction_$key"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 20.sp,
                    color = Color.White,
                    modifier = Modifier.alpha(0.30f)
                )
            }
        }
    }
    val chatButton: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(role = Role.Button, onClick = onOpenChat)
                .testTag(TestTags.OPEN_CHAT),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = stringResource(R.string.watch_chat_title),
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(24.dp)
            )
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unread > 9) "9+" else unread.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            emojiButtons()
            chatButton()
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            emojiButtons()
            chatButton()
        }
    }
}

@Composable
private fun ChatInputRow(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    focusRequester: FocusRequester?,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = draft,
            onValueChange = onDraftChange,
            singleLine = false,
            maxLines = 3,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            cursorBrush = SolidColor(Color(0xFF93C5FD)),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { onFocusChanged(it.isFocused) }
        ) { inner ->
            if (draft.isEmpty()) {
                Text(
                    text = stringResource(R.string.watch_chat_hint),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 15.sp
                )
            }
            inner()
        }
        IconButton(onClick = onSend, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.watch_send),
                tint = if (draft.isNotBlank()) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp)
            )
        }
        if (onClose != null) {
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.drawer_close),
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatSplitPanel(
    ui: WatchUiState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty()) runCatching { listState.animateScrollToItem(ui.messages.size - 1) }
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 4.dp
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.watch_chat_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.drawer_close),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            if (ui.messages.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.watch_chat_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = ui.messages, key = { it.id }) { msg ->
                        HallMessageRow(msg) { }
                    }
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                ChatInputRow(
                    draft = draft,
                    onDraftChange = onDraftChange,
                    onSend = onSend,
                    onFocusChanged = onFocusChanged,
                    focusRequester = focusRequester,
                    onClose = null,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun LaneMessageLine(line: LaneLine, onExpired: (Long) -> Unit) {
    var visible by remember(line.id) { mutableStateOf(false) }
    LaunchedEffect(line.id) {
        visible = true
        delay(3600)
        visible = false
        delay(1400)
        onExpired(line.id)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(animationSpec = tween(200), initialOffsetY = { it / 2 }),
        exit = fadeOut(tween(1300)) +
            slideOutVertically(animationSpec = tween(1400), targetOffsetY = { -it * 3 }) +
            scaleOut(tween(1400), targetScale = 1.08f)
    ) {
        val color = laneSenderColor(line.sender)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(line.sender.take(12)) }
                append("  ")
                append(line.text)
            },
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                shadow = Shadow(color = Color.Black, blurRadius = 6f, offset = Offset(0f, 1f)),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        )
    }
}

@Composable
private fun ReactionLane(
    reactions: List<ReactionFloat>,
    onExpired: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        reactions.takeLast(6).forEach { r ->
            ReactionFloatItem(r, onExpired)
        }
    }
}

@Composable
private fun ReactionFloatItem(r: ReactionFloat, onExpired: (Long) -> Unit) {
    var visible by remember(r.id) { mutableStateOf(false) }
    LaunchedEffect(r.id) {
        visible = true
        delay(2200)
        visible = false
        delay(800)
        onExpired(r.id)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) +
            slideInVertically(animationSpec = tween(220), initialOffsetY = { it }) +
            scaleIn(tween(220), initialScale = 0.6f),
        exit = fadeOut(tween(750)) +
            slideOutVertically(animationSpec = tween(800), targetOffsetY = { -it * 2 }) +
            scaleOut(tween(800), targetScale = 1.25f)
    ) {
        Text(
            text = r.emoji,
            fontSize = 34.sp,
            color = Color.White,
            style = TextStyle(
                shadow = Shadow(color = Color.Black, blurRadius = 8f, offset = Offset(0f, 2f))
            )
        )
    }
}

@Composable
private fun PendingGuestsDialog(
    guests: List<PendingGuestUi>,
    onAllow: (String) -> Unit,
    onReject: (String) -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.join_requests_title, guests.size)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                guests.forEach { g ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = g.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onAllow(g.id) }) {
                            Text(stringResource(R.string.join_allow), color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { onReject(g.id) }) {
                            Text(stringResource(R.string.join_reject), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.join_requests_close)) }
        }
    )
}

// ------------------------------------------------------------------------------------------------ layers

@Composable
private fun WatchInitError(onLeave: () -> Unit, message: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.watch_init_error_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        GradientButton(text = stringResource(R.string.watch_retry), onClick = onLeave, icon = Icons.Rounded.Refresh)
    }
}

@Composable
private fun RemoteScreenLayer(vm: WatchViewModel, share: ScreenShareUi, modifier: Modifier = Modifier) {
    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            vm.attachScreenSurface(Surface(st))
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            vm.attachScreenSurface(null)
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio((share.width.toFloat() / share.height.toFloat()).coerceIn(0.3f, 3f))
        )
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            contentColor = Color.White,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp)
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ScreenShare, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.share_screen_active_by, share.senderName),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomLayer(
    ui: WatchUiState,
    vm: WatchViewModel,
    onPickSource: () -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mode = vm.config.mode
    Box(
        modifier = modifier
            .background(Brush.verticalGradient(listOf(Color(0xFF070C1E), Color(0xFF101A45), Color(0xFF24105A))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.wmt_logo),
                contentDescription = null,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(24.dp))
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                Text(
                    text = RoomCodes.pretty(vm.config.roomCode),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallGlassButton(text = stringResource(R.string.watch_copy), icon = Icons.Rounded.ContentCopy, onClick = onCopyCode)
                    SmallGlassButton(text = stringResource(R.string.watch_share), icon = Icons.Rounded.Share, onClick = onShareCode)
                }
            }
            if (mode == WatchMode.LAN_HOST && ui.hostIps.isNotEmpty()) {
                SmallGlassButton(
                    text = stringResource(R.string.watch_host_ready, "\u202A${ui.hostIps.first()}\u202C"),
                    icon = Icons.Rounded.Wifi,
                    onClick = { onCopyText(ui.hostIps.first()) }
                )
            }
            val prompt = if (vm.config.bothLocal) {
                stringResource(R.string.both_local_wait)
            } else when (mode) {
                WatchMode.ONLINE_HOST -> stringResource(R.string.watch_no_source_host)
                WatchMode.ONLINE_GUEST -> stringResource(R.string.watch_no_source_guest)
                WatchMode.LAN_HOST -> stringResource(R.string.watch_no_source_host)
                WatchMode.LAN_GUEST -> stringResource(R.string.watch_no_source_guest)
            }
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            if (vm.config.bothLocal) {
                GradientButton(
                    text = stringResource(R.string.both_local_pick),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Movie,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            } else if (mode == WatchMode.LAN_HOST) {
                GradientButton(
                    text = stringResource(R.string.watch_pick_file),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Movie,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            } else if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                GradientButton(
                    text = stringResource(R.string.watch_pick_url),
                    onClick = onPickSource,
                    icon = Icons.Rounded.Link,
                    modifier = Modifier.fillMaxWidth(0.86f).testTag(TestTags.PICK_SOURCE)
                )
            }
        }
    }
}

@Composable
private fun SmallGlassButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        contentColor = Color.White,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

// ------------------------------------------------------------------------------------------------ overlays

@Composable
private fun TopOverlay(
    ui: WatchUiState,
    vm: WatchViewModel,
    moreExpanded: Boolean,
    onMoreExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenVoice: () -> Unit,
    onCopyCode: () -> Unit,
    onCopyText: (String) -> Unit,
    onPickSource: () -> Unit,
    onJumpTime: () -> Unit,
    onToggleMic: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onShareScreen: () -> Unit,
    onStopShare: () -> Unit,
    onRetryConnection: () -> Unit,
    onCloseRoom: () -> Unit,
    onLeave: () -> Unit
) {
    val mode = vm.config.mode
    val online = mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.82f), Color.Black.copy(alpha = 0.38f), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag(TestTags.WATCH_BACK)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.watch_leave),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            if (online) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onCopyCode)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (ui.conn == ConnState.CONNECTED) Color(0xFF34D399) else Color(0xFFFBBF24))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = RoomCodes.pretty(vm.config.roomCode),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            val count = ui.participants.size.coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenVoice)
                    .testTag(TestTags.OPEN_VOICE)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.People, contentDescription = stringResource(R.string.watch_people_label), tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "\u202A$count/8\u202C",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            val myMicOn = ui.participants.firstOrNull { it.isMe }?.micOn == true
            IconButton(onClick = onToggleMic, modifier = Modifier.size(40.dp).testTag(TestTags.MIC_QUICK)) {
                Icon(
                    imageVector = if (myMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = stringResource(if (myMicOn) R.string.voice_mic_off else R.string.voice_mic_on),
                    tint = if (myMicOn) Color(0xFFFCA5A5) else Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box {
                IconButton(onClick = { onMoreExpandedChange(true) }, modifier = Modifier.size(40.dp).testTag(TestTags.MORE_MENU)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.watch_more), tint = Color.White, modifier = Modifier.size(21.dp))
                }
                DropdownMenu(expanded = moreExpanded, onDismissRequest = { onMoreExpandedChange(false) }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.watch_change_film)) },
                        leadingIcon = { Icon(if (mode == WatchMode.LAN_HOST || mode == WatchMode.LAN_GUEST) Icons.Rounded.Movie else Icons.Rounded.Link, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onPickSource()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.time_jump_title)) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onJumpTime()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.subtitle_title)) },
                        leadingIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onOpenSubtitles()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (ui.iAmSharingScreen) R.string.share_screen_stop else R.string.share_screen)) },
                        leadingIcon = { Icon(if (ui.iAmSharingScreen) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare, contentDescription = null) },
                        enabled = ui.iAmSharingScreen || ui.screenShare == null,
                        onClick = {
                            onMoreExpandedChange(false)
                            if (ui.iAmSharingScreen) onStopShare() else onShareScreen()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.drawer_voice_people)) },
                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onOpenVoice()
                        }
                    )
                    if (vm.isHost) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.room_close_all)) },
                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                            onClick = {
                                onMoreExpandedChange(false)
                                onCloseRoom()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.watch_leave)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                        onClick = {
                            onMoreExpandedChange(false)
                            onLeave()
                        }
                    )
                }
            }
        }
        RoomStatus(ui, vm, onCopyText, onRetryConnection)
    }
}

@Composable
private fun RoomStatus(
    ui: WatchUiState,
    vm: WatchViewModel,
    onCopyText: (String) -> Unit,
    onRetryConnection: () -> Unit
) {
    val mode = vm.config.mode
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (mode == WatchMode.LAN_HOST && ui.hostIps.isNotEmpty()) {
            val ip = ui.hostIps.first()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.14f),
                contentColor = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCopyText(ip) }
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.watch_host_ready, "\u202A$ip\u202C"),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
        when (ui.conn) {
            ConnState.CONNECTING -> StatusPill(stringResource(R.string.watch_connecting_server))
            ConnState.RECONNECTING -> StatusPill(stringResource(R.string.watch_reconnecting))
            ConnState.WAITING_PEER -> {
                val text = when (mode) {
                    WatchMode.ONLINE_HOST -> stringResource(R.string.watch_waiting_partner)
                    WatchMode.ONLINE_GUEST, WatchMode.LAN_GUEST -> stringResource(R.string.watch_waiting_host)
                    WatchMode.LAN_HOST -> stringResource(R.string.watch_host_waiting)
                }
                StatusPill(text)
            }
            ConnState.CONNECTED -> Unit
            ConnState.ERROR -> {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF7F1D1D).copy(alpha = 0.88f), contentColor = Color.White) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(if (mode == WatchMode.LAN_GUEST) R.string.watch_lan_closed else R.string.watch_error),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (mode == WatchMode.LAN_GUEST || mode == WatchMode.LAN_HOST) {
                            TextButton(
                                onClick = onRetryConnection,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(stringResource(R.string.watch_retry), color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.14f), contentColor = Color.White) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun BottomControls(
    ui: WatchUiState,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit,
    onJumpTime: () -> Unit,
    onRotate: () -> Unit
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val duration = ui.durationMs.coerceAtLeast(0L)
    val sliderMax = duration.toFloat().coerceAtLeast(1f)
    val rawPos = dragging?.toLong() ?: ui.positionMs
    val shownPos = if (duration > 0) rawPos.coerceIn(0L, duration) else 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.9f))
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "\u202A${formatTimeMs(shownPos)}\u202C",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
            Slider(
                value = shownPos.toFloat().coerceIn(0f, sliderMax),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { onSeek(it.toLong()) }
                    dragging = null
                },
                valueRange = 0f..sliderMax,
                enabled = duration > 0,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color(0xFF60A5FA),
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                )
            )
            Text(
                text = "\u202A${formatTimeMs(duration)}\u202C",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f)
            )
        }
        Box(Modifier.fillMaxWidth().height(54.dp)) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                IconButton(onClick = { onSkip(-10_000L) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.watch_back_10), tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(brandGradient())
                        .clickable(role = Role.Button, onClick = onToggle)
                        .testTag(TestTags.PLAY_TOGGLE),
                    contentAlignment = Alignment.Center
                ) {
                    if (ui.isBuffering && ui.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 3.dp)
                    } else {
                        Icon(
                            imageVector = if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (ui.isPlaying) R.string.watch_pause else R.string.watch_play),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(onClick = { onSkip(10_000L) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.watch_forward_10), tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
            Row(modifier = Modifier.align(Alignment.CenterEnd)) {
                IconButton(onClick = onJumpTime, modifier = Modifier.size(40.dp).testTag(TestTags.OPEN_TIME_JUMP)) {
                    Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.time_jump_title), tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onRotate, modifier = Modifier.size(40.dp).testTag(TestTags.TOGGLE_ORIENTATION)) {
                    Icon(Icons.Rounded.ScreenRotation, contentDescription = stringResource(R.string.rotate_screen), tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun GestureHudView(hud: GestureHud, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.82f),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.width(if (hud.kind == GestureKind.Seek) 170.dp else 210.dp).padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (hud.kind) {
                GestureKind.Seek -> {
                    Icon(
                        imageVector = if (hud.positive) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = hud.text ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = hud.subtext ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                else -> {
                    Icon(
                        imageVector = if (hud.kind == GestureKind.Volume) Icons.Rounded.VolumeUp else Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.value.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(brandGradient())
                        )
                    }
                    Text(
                        text = "${(hud.value.coerceIn(0f, 1f) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(if (hud.kind == GestureKind.Volume) R.string.gesture_volume else R.string.gesture_brightness),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ drawer

@Composable
private fun DrawerPanel(
    ui: WatchUiState,
    vm: WatchViewModel,
    tab: Int,
    onTabChange: (Int) -> Unit,
    onClose: () -> Unit,
    onSendChat: (String) -> Unit,
    onTyping: () -> Unit,
    onStopTyping: () -> Unit,
    onToggleMic: () -> Unit,
    onStartShare: () -> Unit,
    onStopShare: () -> Unit,
    onAllowGuest: (String) -> Unit,
    onRejectGuest: (String) -> Unit,
    onKickPeer: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp),
        shadowElevation = 18.dp
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.drawer_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.drawer_subtitle, RoomCodes.pretty(vm.config.roomCode).ifBlank { stringResource(R.string.app_name) }, ui.participants.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag(TestTags.CLOSE_DRAWER)) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.drawer_close))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerTab(
                    selected = tab == 0,
                    icon = Icons.Rounded.ChatBubbleOutline,
                    text = stringResource(R.string.drawer_chat),
                    badge = ui.unreadCount,
                    onClick = { onTabChange(0) },
                    tag = TestTags.DRAWER_CHAT_TAB,
                    modifier = Modifier.weight(1f)
                )
                DrawerTab(
                    selected = tab == 1,
                    icon = Icons.Rounded.Mic,
                    text = stringResource(R.string.drawer_voice_people),
                    badge = 0,
                    onClick = { onTabChange(1) },
                    tag = TestTags.DRAWER_VOICE_TAB,
                    modifier = Modifier.weight(1f)
                )
            }
            if (tab == 0) {
                ChatPanel(ui, onSendChat, onTyping, onStopTyping, Modifier.weight(1f))
            } else {
                VoicePanel(ui, onToggleMic, onStartShare, onStopShare, onAllowGuest, onRejectGuest, onKickPeer, vm.isHost, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DrawerTab(
    selected: Boolean,
    icon: ImageVector,
    text: String,
    badge: Int,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) {
        brandGradient()
    } else {
        Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
    }
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badge > 0) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(0xFFEF4444)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badge > 9) "9+" else badge.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ChatPanel(
    ui: WatchUiState,
    onSendChat: (String) -> Unit,
    onTyping: () -> Unit,
    onStopTyping: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    var keyboardVisible by remember { mutableStateOf(true) }
    val cfgLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    var isPersian by remember { mutableStateOf(cfgLocale == "fa") }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty()) {
            listState.animateScrollToItem(ui.messages.size - 1)
        }
    }
    LaunchedEffect(draft) {
        if (draft.isNotEmpty()) {
            onTyping()
            delay(2500)
            onStopTyping()
        } else {
            onStopTyping()
        }
    }
    val sendDraft: () -> Unit = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            draft = ""
            onSendChat(text)
        }
    }
    Column(modifier.fillMaxWidth()) {
        if (ui.typingNames.isNotEmpty()) {
            Text(
                text = stringResource(R.string.drawer_typing, ui.typingNames.joinToString(", ")),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (ui.messages.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    IconBadge(Icons.Rounded.ChatBubbleOutline, MaterialTheme.colorScheme.primary, size = 52.dp)
                    Text(
                        text = stringResource(R.string.watch_chat_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = ui.messages, key = { it.id }) { msg ->
                    ChatBubble(msg)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .weight(1f)
                    .clickable { keyboardVisible = !keyboardVisible }
            ) {
                Text(
                    text = draft.ifBlank { stringResource(R.string.watch_chat_hint) },
                    color = if (draft.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (draft.isNotBlank()) brandGradient()
                        else Brush.linearGradient(listOf(Color(0xFF9AA3C7), Color(0xFF9AA3C7)))
                    )
                    .clickable(enabled = draft.isNotBlank(), role = Role.Button, onClick = sendDraft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.watch_send),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (keyboardVisible) {
            ChatKeyboard(
                persian = isPersian,
                onLangToggle = { isPersian = !isPersian },
                onKey = { ch -> if (draft.length < 2000) draft += ch },
                onBackspace = { if (draft.isNotEmpty()) draft = draft.dropLast(1) },
                onSend = sendDraft,
                onHide = { keyboardVisible = false }
            )
        }
    }
}

@Composable
private fun ChatKeyboard(
    persian: Boolean,
    onLangToggle: () -> Unit,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onSend: () -> Unit,
    onHide: () -> Unit
) {
    val faRows = listOf(
        listOf("ض","ص","ث","ق","ف","غ","ع","ه"),
        listOf("خ","ح","ج","چ","ش","س","ی","ب"),
        listOf("ل","ا","ت","ن","م","ک","گ","و"),
        listOf("ژ","ظ","ط","ز","ر","ذ","د","پ")
    )
    val enRows = listOf(
        listOf("q","w","e","r","t","y","u","i"),
        listOf("a","s","d","f","g","h","j","k"),
        listOf("z","x","c","v","b","n","m","p"),
        listOf("1","2","3","4","5","6","7","8")
    )
    val rows = if (persian) faRows else enRows
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clickable { onKey(ch) }
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = ch,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                KeyChip(if (persian) "EN" else "فا", Modifier.weight(1f), onLangToggle)
                KeyChip("،", Modifier.weight(0.7f)) { onKey("،") }
                KeyChip("؟", Modifier.weight(0.7f)) { onKey("؟") }
                KeyChip("⎵", Modifier.weight(2.2f)) { onKey(" ") }
                KeyChip("⌫", Modifier.weight(1f), onBackspace)
                KeyChip("ارسال", Modifier.weight(1.4f), onSend)
                KeyChip("⌨", Modifier.weight(0.8f), onHide)
            }
        }
    }
}

@Composable
private fun KeyChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        modifier = modifier.height(32.dp).clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage) {
    val bubbleColor = if (msg.mine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (msg.mine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val time = remember(msg.timeMs) {
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(msg.timeMs))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.mine) Alignment.End else Alignment.Start
    ) {
        if (!msg.mine) {
            Text(
                text = msg.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
            )
        }
        Surface(color = bubbleColor, shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 240.dp)) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(text = msg.text, color = textColor, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "\u202A$time\u202C",
                    color = textColor.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun VoicePanel(
    ui: WatchUiState,
    onToggleMic: () -> Unit,
    onStartShare: () -> Unit,
    onStopShare: () -> Unit,
    onAllowGuest: (String) -> Unit,
    onRejectGuest: (String) -> Unit,
    onKickPeer: (String) -> Unit,
    isHost: Boolean,
    modifier: Modifier = Modifier
) {
    val micOn = ui.participants.firstOrNull { it.isMe }?.micOn == true
    val iAmHost = isHost
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pending join requests stay here until the host accepts or rejects them.
        if (ui.pendingGuests.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.join_requests_title, ui.pendingGuests.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    ui.pendingGuests.forEach { g ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = g.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onAllowGuest(g.id) }) { Text(stringResource(R.string.join_allow)) }
                            TextButton(onClick = { onRejectGuest(g.id) }) { Text(stringResource(R.string.join_reject)) }
                        }
                    }
                }
            }
        }
        // Microphone card
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(
                            if (micOn) Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
                            else brandGradient()
                        )
                        .clickable(role = Role.Button, onClick = onToggleMic)
                        .testTag(TestTags.MIC_TOGGLE),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = stringResource(if (micOn) R.string.voice_mic_off else R.string.voice_mic_on),
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = stringResource(if (micOn) R.string.voice_mic_off else R.string.voice_mic_on),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.voice_mic_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.voice_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Screen share card
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.ScreenShare, MaterialTheme.colorScheme.secondary, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_screen),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val stateText = when {
                            ui.screenShare != null -> stringResource(R.string.share_screen_active_by, ui.screenShare.senderName)
                            ui.iAmSharingScreen -> stringResource(R.string.share_screen_on)
                            else -> stringResource(R.string.share_screen_desc)
                        }
                        Text(
                            text = stateText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (ui.iAmSharingScreen) {
                    GradientButton(
                        text = stringResource(R.string.share_screen_stop),
                        onClick = onStopShare,
                        icon = Icons.Rounded.StopScreenShare,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp,
                        brush = Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
                    )
                } else {
                    GradientButton(
                        text = stringResource(R.string.share_screen),
                        onClick = onStartShare,
                        icon = Icons.Rounded.ScreenShare,
                        enabled = ui.screenShare == null,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
                    if (ui.screenShare != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.share_screen_busy),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // People list
        Text(
            text = stringResource(R.string.voice_people_title, ui.participants.size, 8),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ui.participants.forEach { p ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (p.isMe) brandGradient()
                                    else Brush.linearGradient(listOf(Color(0xFF0891B2), Color(0xFF4F46E5)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.name.trim().take(1).uppercase().ifEmpty { "?" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (p.isMe) {
                                    Spacer(Modifier.width(6.dp))
                                    MiniTag(stringResource(R.string.voice_badge_you), MaterialTheme.colorScheme.primary)
                                }
                                if (p.isMaster) {
                                    Spacer(Modifier.width(4.dp))
                                    MiniTag(stringResource(R.string.voice_badge_host), MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            Text(
                                text = stringResource(if (p.micOn) R.string.voice_badge_mic else R.string.voice_badge_muted),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (iAmHost && !p.isMe) {
                            IconButton(onClick = { onKickPeer(p.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.kick_member),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (p.micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = if (p.micOn) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// ------------------------------------------------------------------------------------------------ dialogs

@Composable
private fun UrlDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.watch_url_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        error = false
                    },
                    placeholder = { Text(stringResource(R.string.watch_url_hint)) },
                    maxLines = 3,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.URL_FIELD)
                )
                Text(
                    text = stringResource(R.string.watch_url_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.watch_url_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = url.trim()
                if (t.startsWith("http://") || t.startsWith("https://")) onConfirm(t) else error = true
            }, modifier = Modifier.testTag(TestTags.URL_OK)) { Text(stringResource(R.string.watch_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

@Composable
private fun TimeJumpDialog(durationMs: Long, onDismiss: () -> Unit, onJump: (Long) -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val submit: () -> Unit = {
        val ms = parseTimestampToMs(input)
        if (ms == null) {
            error = true
        } else {
            onJump(ms)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.time_jump_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.time_jump_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.take(12)
                        error = false
                    },
                    placeholder = { Text(stringResource(R.string.time_jump_hint)) },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.TIME_FIELD)
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.time_jump_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (durationMs > 0) {
                    Text(
                        text = "\u202A${formatTimeMs(durationMs)}\u202C",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, modifier = Modifier.testTag(TestTags.TIME_OK)) { Text(stringResource(R.string.watch_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

// ------------------------------------------------------------------------------------------------ helpers

@Composable
private fun Modifier.videoGestures(
    onTap: () -> Unit,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapRight: () -> Unit,
    onVerticalStart: (Int) -> Unit,
    onVerticalDrag: (Int, Float) -> Unit,
    onSeekStart: () -> Long,
    onSeekDrag: (Long, Float) -> Long,
    onSeekEnd: (Long) -> Unit
): Modifier {
    val tapState = rememberUpdatedStateCompat(onTap)
    val leftState = rememberUpdatedStateCompat(onDoubleTapLeft)
    val rightState = rememberUpdatedStateCompat(onDoubleTapRight)
    val verticalStartState = rememberUpdatedStateCompat(onVerticalStart)
    val verticalDragState = rememberUpdatedStateCompat(onVerticalDrag)
    val seekStartState = rememberUpdatedStateCompat(onSeekStart)
    val seekDragState = rememberUpdatedStateCompat(onSeekDrag)
    val seekEndState = rememberUpdatedStateCompat(onSeekEnd)
    return this
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { tapState.value.invoke() },
                onDoubleTap = { offset ->
                    val w = size.width.toFloat()
                    if (w > 0f) {
                        if (offset.x >= w / 2f) rightState.value.invoke() else leftState.value.invoke()
                    }
                }
            )
        }
        .pointerInput(Unit) {
            var mode = 0 // 0 = undecided, 1 = horizontal seek, 3 = vertical
            var zone = 1 // 1 = left half (brightness), 2 = right half (volume)
            var dxTotal = 0f
            var dyTotal = 0f
            var seekStart = 0L
            var lastSeekTarget = 0L
            detectDragGestures(
                onDragStart = { offset ->
                    mode = 0
                    dxTotal = 0f
                    dyTotal = 0f
                    val w = size.width.toFloat()
                    zone = if (w > 0f && offset.x >= w / 2f) 2 else 1
                    seekStart = seekStartState.value.invoke()
                    lastSeekTarget = seekStart
                },
                onDragEnd = {
                    if (mode == 1) seekEndState.value.invoke(lastSeekTarget)
                    mode = 0
                },
                onDragCancel = { mode = 0 },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    dxTotal += dragAmount.x
                    dyTotal += dragAmount.y
                    if (mode == 0) {
                        if (kotlin.math.abs(dxTotal) + kotlin.math.abs(dyTotal) < 2f) return@detectDragGestures
                        mode = if (kotlin.math.abs(dxTotal) >= kotlin.math.abs(dyTotal)) 1 else 3
                        if (mode == 3) verticalStartState.value.invoke(zone)
                    }
                    if (mode == 1) {
                        lastSeekTarget = seekDragState.value.invoke(seekStart, dxTotal / w)
                    } else if (mode == 3) {
                        verticalDragState.value.invoke(zone, -dyTotal / h * 1.35f)
                    }
                }
            )
        }
}

@Composable
private fun <T> rememberUpdatedStateCompat(value: T) = androidx.compose.runtime.rememberUpdatedState(value)

@Composable
private fun FullscreenEffect(fullscreen: Boolean) {
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    var hadFullscreen by remember { mutableStateOf(false) }
    DisposableEffect(fullscreen, activity) {
        val act = activity
        if (act != null) {
            val controller = WindowInsetsControllerCompat(act.window, act.window.decorView)
            if (fullscreen) {
                hadFullscreen = true
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else if (hadFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (fullscreen && act != null) {
                WindowInsetsControllerCompat(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
private fun DialogActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, MaterialTheme.colorScheme.primary, size = 38.dp, corner = 12.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
private fun SourceDialog(
    ui: WatchUiState,
    mode: WatchMode,
    onDismiss: () -> Unit,
    onPickUrl: () -> Unit,
    onAddToLibrary: () -> Unit,
    onUseLibrary: (LibraryFilm) -> Unit,
    onDeleteLibrary: (LibraryFilm) -> Unit,
    onUpload: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.source_dialog_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                    DialogActionRow(
                        icon = Icons.Rounded.Link,
                        title = stringResource(R.string.watch_pick_url),
                        subtitle = stringResource(R.string.source_url_desc),
                        enabled = true,
                        onClick = onPickUrl
                    )
                }
                DialogActionRow(
                    icon = Icons.Rounded.Share,
                    title = stringResource(R.string.upload_link_title),
                    subtitle = stringResource(R.string.upload_link_desc),
                    enabled = true,
                    onClick = onUpload
                )
                DialogActionRow(
                    icon = Icons.Rounded.Upload,
                    title = stringResource(R.string.library_add_title),
                    subtitle = stringResource(R.string.library_add_desc),
                    enabled = !ui.libraryBusy,
                    onClick = onAddToLibrary,
                    trailing = if (ui.libraryBusy) {
                        { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }
                    } else {
                        null
                    }
                )
                if (ui.library.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    ui.library.forEach { film ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable(enabled = !ui.libraryBusy) { onUseLibrary(film) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(Icons.Rounded.Movie, MaterialTheme.colorScheme.primary, size = 36.dp, corner = 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = film.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatSize(context, film.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteLibrary(film) }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.library_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.library_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (mode == WatchMode.LAN_GUEST) {
                    Text(
                        text = stringResource(R.string.library_guest_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (mode == WatchMode.ONLINE_HOST || mode == WatchMode.ONLINE_GUEST) {
                    Text(
                        text = stringResource(R.string.library_online_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

@Composable
private fun SubtitleRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SubtitleDialog(
    ui: WatchUiState,
    hasSource: Boolean,
    onDismiss: () -> Unit,
    onOff: () -> Unit,
    onAuto: () -> Unit,
    onSelect: (Int) -> Unit,
    onAddFile: () -> Unit,
    onRemoveExternal: () -> Unit,
    onSetSize: (Float) -> Unit,
    onSetBg: (Int) -> Unit,
    onSetOpacity: (Float) -> Unit,
    onSetTextColor: (Int) -> Unit,
    onSetBold: (Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.subtitle_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (!hasSource) {
                    Text(
                        text = stringResource(R.string.subtitle_need_film),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SubtitleRow(text = stringResource(R.string.subtitle_off), selected = ui.subtitlesOff, onClick = onOff)
                    SubtitleRow(
                        text = stringResource(R.string.subtitle_auto),
                        selected = !ui.subtitlesOff && ui.subtitleTracks.none { it.selected } && ui.externalSubtitleName == null,
                        onClick = onAuto
                    )
                    ui.subtitleTracks.forEach { track ->
                        SubtitleRow(
                            text = track.label,
                            selected = !ui.subtitlesOff && track.selected,
                            onClick = { onSelect(track.groupIndex) }
                        )
                    }
                    if (ui.subtitleTracks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.subtitle_none_embedded),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                if (ui.externalSubtitleName != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ui.externalSubtitleName,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = onRemoveExternal, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(stringResource(R.string.subtitle_remove_file))
                        }
                    }
                }
                GradientButton(
                    text = stringResource(R.string.subtitle_add_file),
                    onClick = onAddFile,
                    icon = Icons.Rounded.Upload,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
                Text(
                    text = stringResource(R.string.subtitle_add_help),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.subtitle_appearance),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.subtitle_size) + "  " + ui.subtitleSizeSp.toInt(),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = ui.subtitleSizeSp,
                    onValueChange = { onSetSize(it) },
                    valueRange = 10f..40f,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.subtitle_bg),
                    style = MaterialTheme.typography.labelMedium
                )
                val bgOptions = listOf(
                    0x00000000 to R.string.subtitle_bg_none,
                    0xCC000000.toInt() to R.string.subtitle_bg_black,
                    0xCC4C1D95.toInt() to R.string.subtitle_bg_purple,
                    0xCCB45309.toInt() to R.string.subtitle_bg_yellow,
                    0xCC1D4ED8.toInt() to R.string.subtitle_bg_blue,
                    0xCCB91C1C.toInt() to R.string.subtitle_color_red,
                    0xCC15803D.toInt() to R.string.subtitle_color_green
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    bgOptions.forEach { (argb, labelRes) ->
                        val selectedBg = ui.subtitleBgArgb == argb
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedBg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            contentColor = if (selectedBg) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSetBg(argb) }
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.subtitle_opacity) + "  " + (ui.subtitleOpacity * 100).toInt() + "٪",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = ui.subtitleOpacity,
                    onValueChange = { onSetOpacity(it) },
                    valueRange = 0f..1f,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.subtitle_text_color),
                    style = MaterialTheme.typography.labelMedium
                )
                val textOptions = listOf(
                    0xFFFFFFFF.toInt() to R.string.subtitle_color_white,
                    0xFFFFFF00.toInt() to R.string.subtitle_color_yellow,
                    0xFF22D3EE.toInt() to R.string.subtitle_color_cyan,
                    0xFF4ADE80.toInt() to R.string.subtitle_color_green,
                    0xFFFB923C.toInt() to R.string.subtitle_color_orange,
                    0xFFF472B6.toInt() to R.string.subtitle_color_pink,
                    0xFFEF4444.toInt() to R.string.subtitle_color_red,
                    0xFF60A5FA.toInt() to R.string.subtitle_color_blue,
                    0xFFA855F7.toInt() to R.string.subtitle_color_purple
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    textOptions.forEach { (argb, labelRes) ->
                        val selectedColor = ui.subtitleTextArgb == argb
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            contentColor = if (selectedColor) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSetTextColor(argb) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.subtitle_bold),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = ui.subtitleBold, onCheckedChange = { onSetBold(it) })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok)) }
        }
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun UploadDialog(
    ui: WatchUiState,
    fileName: String?,
    onPickFile: () -> Unit,
    onStart: () -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.upload_link_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.upload_link_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GradientButton(
                    text = if (fileName == null) stringResource(R.string.upload_pick_file) else fileName,
                    onClick = onPickFile,
                    icon = Icons.Rounded.Movie,
                    enabled = !ui.uploadBusy,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = FileUploader.SERVICE,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.upload_pomf_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (ui.uploadBusy) {
                    LinearProgressIndicator(
                        progress = { ui.uploadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.upload_progress, ui.uploadProgress),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (ui.uploadError) {
                    Text(
                        text = stringResource(R.string.upload_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (ui.uploadUrl != null) {
                    Text(
                        text = ui.uploadUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedButton(
                        onClick = { onCopy(ui.uploadUrl) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.upload_copy_link))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onStart,
                enabled = fileName != null && !ui.uploadBusy
            ) { Text(stringResource(R.string.upload_start)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel)) }
        }
    )
}

private fun laneSenderColor(name: String): Color {
    val palette = listOf(
        Color(0xFF93C5FD), Color(0xFFFCA5A5), Color(0xFF86EFAC), Color(0xFFFDE68A),
        Color(0xFFC4B5FD), Color(0xFF67E8F9), Color(0xFFF9A8D4), Color(0xFFFDBA74)
    )
    val h = name.fold(0) { acc, c -> (acc * 31 + c.code) and 0x7fffffff }
    return palette[h % palette.size]
}

private fun formatSize(context: Context, bytes: Long): String =
    if (bytes <= 0) "" else context.getString(R.string.size_mb, String.format(java.util.Locale.US, "%.1f", bytes / 1048576.0))

private fun queryDisplayName(context: Context, uri: Uri): String? {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0)
        }
    }
    return name ?: uri.lastPathSegment
}
