package com.famo2004.hampardeh.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.net.LanDiscovery
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.net.queryLocalVideo
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    lang: String,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit
) {
    var showJoinOnline by remember { mutableStateOf(false) }
    var showJoinLan by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.home_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                TextButton(onClick = onToggleLang) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.home_lang_toggle))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF6C4CE0), Color(0xFFD93A72))
                        )
                    )
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_tagline),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_online_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_online_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_HOST, roomCode = RoomCodes.generate()))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.home_create_room),
                                textAlign = TextAlign.Center
                            )
                        }
                        FilledTonalButton(
                            onClick = { showJoinOnline = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.home_join_room),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_online_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_offline_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_offline_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onOpenWatch(WatchConfig(mode = WatchMode.LAN_HOST)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.home_host_offline),
                                textAlign = TextAlign.Center
                            )
                        }
                        FilledTonalButton(
                            onClick = { showJoinLan = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.home_join_host),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showJoinOnline) {
        JoinOnlineDialog(
            onDismiss = { showJoinOnline = false },
            onJoin = { code ->
                showJoinOnline = false
                onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_GUEST, roomCode = code))
            }
        )
    }
    if (showJoinLan) {
        JoinLanDialog(
            onDismiss = { showJoinLan = false },
            onJoin = { cfg ->
                showJoinLan = false
                onOpenWatch(cfg)
            }
        )
    }
}

@Composable
private fun JoinOnlineDialog(onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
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
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
                    modifier = Modifier.fillMaxWidth()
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dlg_cancel)) }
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
                FilledTonalButton(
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.dlg_pick_my_file))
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
