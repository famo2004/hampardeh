package com.famo2004.hampardeh.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.net.RoomCodes
import com.famo2004.hampardeh.ui.components.wmtFieldColors
import com.famo2004.hampardeh.ui.watch.MediaKind
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchMode

data class TransferTarget(val uri: String, val name: String, val kind: MediaKind)

@Composable
fun TransferDialog(target: TransferTarget, onOpenWatch: (WatchConfig) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE) }
    val name = prefs.getString("display_name", "") ?: ""
    var chooseRoom by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    fun displayName() = name.trim().ifBlank { "کاربر" }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.transfer_title), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val newCode = RoomCodes.generate()
                        onDismiss()
                        onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_HOST, roomCode = newCode, displayName = displayName(), bothLocal = true, mediaKind = target.kind, localCopyUri = target.uri, localCopyName = target.name))
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.transfer_create), color = Color.White, maxLines = 1) }
                    OutlinedButton(onClick = { chooseRoom = true }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.transfer_have_room), color = Color.White, maxLines = 1) }
                }
                if (chooseRoom) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(12); error = false }, singleLine = true, isError = error, placeholder = { Text("ABCD-EFGH") }, colors = wmtFieldColors(), modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        val norm = RoomCodes.normalize(code)
                        if (!RoomCodes.isValid(norm)) { error = true; return@TextButton }
                        onDismiss()
                        onOpenWatch(WatchConfig(mode = WatchMode.ONLINE_GUEST, roomCode = norm, displayName = displayName(), bothLocal = true, mediaKind = target.kind, localCopyUri = target.uri, localCopyName = target.name))
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.transfer_join), color = MaterialTheme.colorScheme.primary) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_cancel), color = Color.White) } }
    )
}
