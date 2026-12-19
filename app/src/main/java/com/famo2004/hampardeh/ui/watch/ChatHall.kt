package com.famo2004.hampardeh.ui.watch

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.screenshare.ScreenShareService
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.theme.BrandBlue

/** Full-screen chat destination with complete history, composer and compact members/voice sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHall(
    vm: WatchViewModel,
    onBack: () -> Unit,
    onLeave: () -> Unit,
    showMembersOnOpen: Boolean = false
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var draft by remember { mutableStateOf("") }
    var showMembers by remember { mutableStateOf(showMembersOnOpen) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.messages.size) {
        if (ui.messages.isNotEmpty()) runCatching { listState.animateScrollToItem(ui.messages.size - 1) }
    }
    LaunchedEffect(Unit) { vm.clearUnread() }
    BackHandler { onBack() }
    val sendNow: () -> Unit = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            vm.sendChat(text.take(500))
            draft = ""
            vm.stopTyping()
        }
    }
    val copyCode: () -> Unit = {
        val code = RoomCodes.pretty(vm.config.roomCode)
        clipboard.setText(AnnotatedString(code))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, R.string.watch_copied, Toast.LENGTH_SHORT).show()
    }
    val shareCode: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.watch_share_text, RoomCodes.pretty(vm.config.roomCode)))
        }
        runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag(TestTags.CHAT_HALL)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag(TestTags.HALL_BACK)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.tab_watch))
            }
            if (vm.config.roomCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable(onClick = copyCode)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dot = when (ui.conn) {
                        ConnState.CONNECTED -> androidx.compose.ui.graphics.Color(0xFF34D399)
                        ConnState.ERROR -> androidx.compose.ui.graphics.Color(0xFFEF4444)
                        else -> androidx.compose.ui.graphics.Color(0xFFFBBF24)
                    }
                    Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = RoomCodes.pretty(vm.config.roomCode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = copyCode) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.watch_copy))
            }
            IconButton(onClick = shareCode) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.watch_share))
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .clickable { showMembers = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.People, contentDescription = stringResource(R.string.drawer_voice_people), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "\u202A${ui.participants.size}/8\u202C",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.watch_more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.watch_leave)) },
                        onClick = {
                            menuOpen = false
                            confirmLeave = true
                        }
                    )
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (ui.messages.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.watch_chat_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp)
                    )
                }
            }
            items(items = ui.messages, key = { it.id }) { msg ->
                HallMessageRow(msg) { text ->
                    clipboard.setText(AnnotatedString(text))
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, R.string.watch_copied, Toast.LENGTH_SHORT).show()
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        if (it.length <= 500) {
                            draft = it
                            if (it.isNotEmpty()) vm.notifyTyping() else vm.stopTyping()
                        }
                    },
                    placeholder = { Text(stringResource(R.string.watch_chat_hint)) },
                    modifier = Modifier.weight(1f).testTag(TestTags.CHAT_HALL_INPUT),
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendNow() })
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = sendNow,
                    modifier = Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.watch_send), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
    if (showMembers) {
        ModalBottomSheet(onDismissRequest = { showMembers = false }) {
            MembersSheetContent(
                ui = ui,
                vm = vm,
                onClose = { showMembers = false }
            )
        }
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_confirm_title)) },
            text = { Text(stringResource(R.string.leave_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { confirmLeave = false; onLeave() }) { Text(stringResource(R.string.watch_leave)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.dlg_cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HallMessageRow(msg: ChatMessage, onCopy: (String) -> Unit) {
    val bubbleColor = if (msg.mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (msg.mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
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
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .combinedClickable(
                    onClick = { },
                    onLongClick = { onCopy(msg.text) }
                )
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(text = msg.text, color = textColor, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "\u202A$time\u202C",
                    color = textColor.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun MembersSheetContent(ui: WatchUiState, vm: WatchViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val myMic = ui.participants.firstOrNull { it.isMe }?.micOn == true
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setMicOn(true)
    }
    val projection = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val data = res.data
        if (res.resultCode == android.app.Activity.RESULT_OK && data != null) {
            runCatching { ScreenShareService.start(context, res.resultCode, data) }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.voice_people_title, ui.participants.size, 8),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GradientButton(
                text = stringResource(if (myMic) R.string.voice_mic_off else R.string.voice_mic_on),
                onClick = {
                    if (myMic) vm.setMicOn(false)
                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.setMicOn(true)
                    else micPerm.launch(Manifest.permission.RECORD_AUDIO)
                },
                icon = if (myMic) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                modifier = Modifier.weight(1f),
                height = 44.dp
            )
            GradientButton(
                text = stringResource(if (ui.iAmSharingScreen) R.string.share_screen_stop else R.string.share_screen),
                onClick = {
                    if (ui.iAmSharingScreen) {
                        ScreenShareService.stop(context)
                    } else if (ui.screenShare == null) {
                        val mpm = context.getSystemService(android.media.projection.MediaProjectionManager::class.java)
                        if (mpm != null) runCatching { projection.launch(mpm.createScreenCaptureIntent()) }
                    }
                },
                icon = if (ui.iAmSharingScreen) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                enabled = ui.screenShare == null || ui.iAmSharingScreen,
                modifier = Modifier.weight(1f),
                height = 44.dp
            )
        }
        Text(
            text = stringResource(R.string.voice_mic_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (ui.pendingGuests.isNotEmpty()) {
            Text(
                text = stringResource(R.string.join_requests_title, ui.pendingGuests.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            ui.pendingGuests.forEach { g ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { vm.approveGuest(g.id) }) { Text(stringResource(R.string.join_allow)) }
                    TextButton(onClick = { vm.rejectGuest(g.id) }) { Text(stringResource(R.string.join_reject)) }
                }
            }
        }
        ui.participants.forEach { p ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(Icons.Rounded.People, MaterialTheme.colorScheme.primary, size = 32.dp, corner = 10.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = buildString {
                            if (p.isMaster) append(stringResource(R.string.voice_badge_host))
                            if (p.isMaster && p.isMe) append(" · ")
                            if (p.isMe) append(stringResource(R.string.voice_badge_you))
                            if (p.isMaster || p.isMe) append(" · ")
                            append(stringResource(if (p.micOn) R.string.voice_badge_mic else R.string.voice_badge_muted))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (vm.isHost && !p.isMe) {
                    IconButton(onClick = { vm.kickPeer(p.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.kick_member), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.drawer_close))
        }
        Spacer(Modifier.height(18.dp))
    }
}
