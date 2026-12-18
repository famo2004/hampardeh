package com.famo2004.hampardeh.ui.home

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.data.RecentRoom
import com.famo2004.hampardeh.data.RoomHistory
import com.famo2004.hampardeh.net.LanDiscovery
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.net.queryLocalVideo
import com.famo2004.hampardeh.ui.TestTags
import com.famo2004.hampardeh.ui.components.GradientButton
import com.famo2004.hampardeh.ui.components.IconBadge
import com.famo2004.hampardeh.ui.components.SoftCard
import com.famo2004.hampardeh.ui.theme.BrandBlue
import com.famo2004.hampardeh.ui.theme.BrandCyan
import com.famo2004.hampardeh.ui.theme.brandGradient
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode
import com.famo2004.hampardeh.update.UpdateChecker
import com.famo2004.hampardeh.update.UpdateInfo
import com.famo2004.hampardeh.util.AppLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    lang: String,
    onSetLang: (String) -> Unit,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    var name by remember { mutableStateOf(prefs.getString("display_name", "") ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var showJoinOnline by remember { mutableStateOf(false) }
    var joinBothLocal by remember { mutableStateOf(false) }
    var showJoinLan by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(RoomHistory.load(context)) }
    val currentVersion = remember(context) { UpdateChecker.currentVersion(context) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val updateScope = rememberCoroutineScope()
    val updateAvailable = updateInfo != null && UpdateChecker.isNewer(updateInfo!!.androidVersion, currentVersion)
    val handleUpdateInfo: (UpdateInfo?, Boolean) -> Unit = { info, manual ->
        if (info == null) {
            if (manual) Toast.makeText(context, R.string.update_check_failed, Toast.LENGTH_SHORT).show()
        } else {
            val newer = UpdateChecker.isNewer(info.androidVersion, currentVersion)
            if (newer) {
                updateInfo = info
                runCatching { UpdateChecker.notifyIfNeeded(context, info) }
                val dismissed = prefs.getString("update_dialog_dismissed", "")
                if (dismissed != info.androidTag || manual) showUpdateDialog = true
            } else if (manual) {
                Toast.makeText(context, R.string.update_up_to_date, Toast.LENGTH_SHORT).show()
            }
        }
    }
    LaunchedEffect(Unit) {
        val info = withContext(Dispatchers.IO) { runCatching { UpdateChecker.fetch() }.getOrNull() }
        handleUpdateInfo(info, false)
    }
    val checkForUpdates: () -> Unit = {
        if (!checkingUpdate) {
            checkingUpdate = true
            updateScope.launch {
                val info = withContext(Dispatchers.IO) { runCatching { UpdateChecker.fetch() }.getOrNull() }
                checkingUpdate = false
                handleUpdateInfo(info, true)
            }
        }
    }
    val hasName: () -> Boolean = {
        if (name.trim().isEmpty()) {
            nameError = true
            false
        } else {
            true
        }
    }
    val openWatch: (WatchConfig) -> Unit = { cfg ->
        val clean = cfg.copy(displayName = name.trim())
        RoomHistory.remember(context, clean)
        recent = RoomHistory.load(context)
        onOpenWatch(clean)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                    )
                )
            )
    ) {
        Scaffold(containerColor = Color.Transparent) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.wmt_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.home_watch_together),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { showLangDialog = true }.testTag(TestTags.HOME_LANG)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = AppLanguages.byCode(lang).nativeName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Hero banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(brandGradient())
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroChip(stringResource(R.string.home_feature_people))
                            HeroChip(stringResource(R.string.home_feature_voice))
                            HeroChip(stringResource(R.string.home_feature_offline))
                        }
                    }
                    Image(
                        painter = painterResource(R.drawable.wmt_logo),
                        contentDescription = null,
                        alpha = 0.18f,
                        modifier = Modifier.align(Alignment.CenterEnd).size(120.dp)
                    )
                }

                // Update card
                if (updateAvailable) {
                    val info = updateInfo!!
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.SystemUpdate, MaterialTheme.colorScheme.primary, size = 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.update_available_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.update_available_text, info.androidVersion) +
                                        if (!info.publishedAt.isNullOrBlank()) "  ·  📅 " + info.publishedAt else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = stringResource(R.string.update_download_apk),
                            onClick = { UpdateChecker.downloadApk(context, info) },
                            icon = Icons.Rounded.SystemUpdate,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            val winUrl = info.windowsUrl
                            if (!winUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { UpdateChecker.openUrl(context, winUrl) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_download_windows),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { UpdateChecker.openUrl(context, info.webUrl) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.update_download_web),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // Name card
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Person, BrandBlue, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                val next = it.take(24)
                                name = next
                                nameError = false
                                prefs.edit().putString("display_name", next).apply()
                            },
                            label = { Text(stringResource(R.string.home_name_label)) },
                            placeholder = { Text(stringResource(R.string.guest_name)) },
                            singleLine = true,
                            isError = nameError,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag(TestTags.NAME_FIELD)
                        )
                    }
                    if (nameError) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.home_name_required),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 54.dp).testTag(TestTags.NAME_ERROR)
                        )
                    }
                }

                // Recent rooms
                if (recent.isNotEmpty()) {
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.History, MaterialTheme.colorScheme.secondary, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.recent_rooms_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        recent.take(4).forEach { r ->
                            RecentRoomRow(
                                room = r,
                                onRejoin = {
                                    if (hasName()) openWatch(r.toConfig(name.trim()))
                                },
                                onDelete = {
                                    RoomHistory.remove(context, r)
                                    recent = RoomHistory.load(context)
                                }
                            )
                        }
                    }
                }

                // Online card
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Videocam, BrandBlue)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_online_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.home_online_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = stringResource(R.string.home_create_room),
                        onClick = {
                            if (hasName()) {
                                openWatch(
                                    WatchConfig(
                                        mode = WatchMode.ONLINE_HOST,
                                        roomCode = RoomCodes.generate(),
                                        displayName = name.trim()
                                    )
                                )
                            }
                        },
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth().testTag(TestTags.HOME_CREATE_ROOM)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { if (hasName()) { joinBothLocal = false; showJoinOnline = true } },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag(TestTags.HOME_JOIN_ROOM)
                    ) {
                        Text(
                            text = stringResource(R.string.home_join_room),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.home_online_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Both have the file (mode 1) card
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Movie, MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_both_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.home_both_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        text = stringResource(R.string.home_both_create),
                        onClick = {
                            if (hasName()) {
                                openWatch(
                                    WatchConfig(
                                        mode = WatchMode.ONLINE_HOST,
                                        roomCode = RoomCodes.generate(),
                                        displayName = name.trim(),
                                        bothLocal = true
                                    )
                                )
                            }
                        },
                        icon = Icons.Rounded.Add,
                        brush = Brush.linearGradient(listOf(BrandCyan, BrandBlue)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { if (hasName()) { joinBothLocal = true; showJoinOnline = true } },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, BrandCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_both_join),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                // Offline card
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Wifi, BrandCyan)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_offline_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.home_offline_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = stringResource(R.string.home_host_offline),
                        onClick = {
                            if (hasName()) {
                                openWatch(WatchConfig(mode = WatchMode.LAN_HOST, displayName = name.trim()))
                            }
                        },
                        icon = Icons.Rounded.Movie,
                        brush = Brush.linearGradient(listOf(BrandCyan, BrandBlue)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { if (hasName()) showJoinLan = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, BrandCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_join_host),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                OutlinedButton(
                    onClick = checkForUpdates,
                    enabled = !checkingUpdate,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag(TestTags.HOME_CHECK_UPDATE)
                ) {
                    if (checkingUpdate) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(R.string.update_check),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showLangDialog) {
        LanguageDialog(
            current = lang,
            onDismiss = { showLangDialog = false },
            onPick = { code ->
                showLangDialog = false
                onSetLang(code)
            }
        )
    }
    if (showJoinOnline) {
        JoinOnlineDialog(
            onDismiss = { showJoinOnline = false },
            onJoin = { code ->
                showJoinOnline = false
                if (hasName()) {
                    openWatch(
                        WatchConfig(
                            mode = WatchMode.ONLINE_GUEST,
                            roomCode = code,
                            displayName = name.trim(),
                            bothLocal = joinBothLocal
                        )
                    )
                }
            }
        )
    }
    if (showJoinLan) {
        JoinLanDialog(
            onDismiss = { showJoinLan = false },
            onJoin = { cfg ->
                showJoinLan = false
                if (hasName()) {
                    openWatch(cfg.copy(displayName = name.trim()))
                }
            }
        )
    }
    if (showUpdateDialog && updateInfo != null) {
        val info = updateInfo!!
        val dismissUpdate: () -> Unit = {
            showUpdateDialog = false
            prefs.edit().putString("update_dialog_dismissed", info.androidTag).apply()
        }
        AlertDialog(
            onDismissRequest = dismissUpdate,
            shape = MaterialTheme.shapes.large,
            title = { Text(stringResource(R.string.update_available_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.update_available_text, info.androidVersion) +
                            if (!info.publishedAt.isNullOrBlank()) "  ·  📅 " + info.publishedAt else ""
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val winUrl = info.windowsUrl
                        if (!winUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { UpdateChecker.openUrl(context, winUrl) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.update_download_windows),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { UpdateChecker.openUrl(context, info.webUrl) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_download_web),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dismissUpdate()
                    UpdateChecker.downloadApk(context, info)
                }) { Text(stringResource(R.string.update_download_apk)) }
            },
            dismissButton = {
                TextButton(onClick = dismissUpdate) { Text(stringResource(R.string.update_later)) }
            }
        )
    }
}

@Composable
private fun RecentRoomRow(room: RecentRoom, onRejoin: () -> Unit, onDelete: () -> Unit) {
    val modeKey = when (room.mode) {
        WatchMode.ONLINE_HOST.name -> R.string.recent_mode_online_host
        WatchMode.ONLINE_GUEST.name -> R.string.recent_mode_online_guest
        WatchMode.LAN_HOST.name -> R.string.recent_mode_lan_host
        else -> R.string.recent_mode_lan_guest
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onRejoin)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (room.code.isNotBlank()) RoomCodes.pretty(room.code) else room.title(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(modeKey) + if (room.bothLocal) " · " + stringResource(R.string.home_both_title) else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onRejoin) { Text(stringResource(R.string.recent_rejoin)) }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.recent_remove), tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.language_title)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(AppLanguages.list, key = { it.code }) { item ->
                    val selected = item.code == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { onPick(item.code) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.nativeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = item.englishName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TestTags.DIALOG_CANCEL)) {
                Text(stringResource(R.string.dlg_cancel))
            }
        }
    )
}

@Composable
private fun HeroChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun JoinOnlineDialog(onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.dlg_join_online_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.uppercase().take(12)
                        error = false
                    },
                    label = { Text(stringResource(R.string.dlg_room_code_label)) },
                    placeholder = { Text("ABCD-EFGH") },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
                    modifier = Modifier.fillMaxWidth().testTag(TestTags.JOIN_CODE_FIELD)
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.dlg_code_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val code = RoomCodes.normalize(input)
                if (RoomCodes.isValid(code)) onJoin(code) else error = true
            }) { Text(stringResource(R.string.dlg_join)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TestTags.DIALOG_CANCEL)) { Text(stringResource(R.string.dlg_cancel)) }
        }
    )
}

@Composable
private fun JoinLanDialog(onDismiss: () -> Unit, onJoin: (WatchConfig) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ip by remember { mutableStateOf("") }
    var port by remember { mutableStateOf(8765) }
    var error by remember { mutableStateOf(false) }
    var notFound by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var fileUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileUri = uri
            fileName = uri.lastPathSegment ?: "video"
            scope.launch {
                val info = withContext(Dispatchers.IO) { queryLocalVideo(context.applicationContext, uri) }
                if (info != null) fileName = info.name
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.dlg_join_lan_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dlg_lan_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = ip,
                    onValueChange = {
                        ip = it
                        error = false
                        notFound = false
                    },
                    label = { Text(stringResource(R.string.dlg_host_ip_label)) },
                    placeholder = { Text("192.168.43.1") },
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.dlg_ip_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (notFound) {
                    Text(
                        text = stringResource(R.string.dlg_not_found),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(
                    onClick = {
                        finding = true
                        notFound = false
                        scope.launch {
                            val found = withContext(Dispatchers.IO) { LanDiscovery.find(3000) }
                            finding = false
                            if (found != null) {
                                ip = found.ip
                                port = found.port
                                error = false
                            } else {
                                notFound = true
                            }
                        }
                    },
                    enabled = !finding,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (finding) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(if (finding) R.string.dlg_finding else R.string.dlg_auto_find),
                        textAlign = TextAlign.Center
                    )
                }
                HorizontalDivider()
                if (fileUri == null) {
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("video/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dlg_pick_my_file), maxLines = 2, textAlign = TextAlign.Center)
                    }
                } else {
                    Text(
                        text = stringResource(R.string.dlg_picked_file, fileName ?: "video"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = {
                        fileUri = null
                        fileName = null
                    }) { Text(stringResource(R.string.dlg_remove_file)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val host = ip.trim()
                if (host.isEmpty()) {
                    error = true
                } else {
                    onJoin(
                        WatchConfig(
                            mode = WatchMode.LAN_GUEST,
                            hostIp = host,
                            hostPort = port,
                            localCopyUri = fileUri?.toString(),
                            localCopyName = fileName
                        )
                    )
                }
            }) { Text(stringResource(R.string.dlg_connect)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel)) }
        }
    )
}
