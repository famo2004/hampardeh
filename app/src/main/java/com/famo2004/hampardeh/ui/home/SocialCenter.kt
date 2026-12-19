package com.famo2004.hampardeh.ui.home

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import com.famo2004.hampardeh.MainActivity
import com.famo2004.hampardeh.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import com.famo2004.hampardeh.ui.components.wmtFieldColors

object SocialStore {
    private const val PREFS = "hampardeh_prefs"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun friends(c: Context): List<String> {
        val raw = prefs(c).getString("wmt_friends", "[]") ?: "[]"
        return runCatching { val a = JSONArray(raw); (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.getOrDefault(emptyList())
    }
    fun saveFriends(c: Context, list: List<String>) {
        prefs(c).edit().putString("wmt_friends", JSONArray(list.distinct()).toString()).apply()
    }

    data class AlarmInfo(val id: Long, val time: String, val roomCode: String, val friends: List<String>, val daily: Boolean)

    fun alarms(c: Context): List<AlarmInfo> {
        val raw = prefs(c).getString("wmt_alarms", "[]") ?: "[]"
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                AlarmInfo(o.optLong("id"), o.optString("time"), o.optString("roomCode"), emptyList(), o.optBoolean("daily"))
            }.filter { it.time.isNotBlank() }
        }.getOrDefault(emptyList())
    }
    fun saveAlarms(c: Context, list: List<AlarmInfo>) {
        val a = JSONArray()
        list.forEach { x -> a.put(JSONObject().put("id", x.id).put("time", x.time).put("roomCode", x.roomCode).put("daily", x.daily)) }
        prefs(c).edit().putString("wmt_alarms", a.toString()).apply()
    }
    fun schedule(c: Context, alarm: AlarmInfo) {
        val parts = alarm.time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val intent = Intent(c, AlarmReceiver::class.java).apply {
            action = "com.famo2004.wmt.ALARM"
            putExtra("id", alarm.id).putExtra("time", alarm.time).putExtra("room", alarm.roomCode).putExtra("daily", alarm.daily)
        }
        val pi = PendingIntent.getBroadcast(c, alarm.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) }
    }
    fun cancel(c: Context, alarm: AlarmInfo) {
        val intent = Intent(c, AlarmReceiver::class.java).apply { action = "com.famo2004.wmt.ALARM" }
        val pi = PendingIntent.getBroadcast(c, alarm.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (c.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pi)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val room = intent.getStringExtra("room").orEmpty()
        val time = intent.getStringExtra("time").orEmpty()
        val daily = intent.getBooleanExtra("daily", false)
        val id = intent.getLongExtra("id", System.currentTimeMillis())
        if (room.isNotBlank()) SocialStore.schedule(context, SocialStore.AlarmInfo(id, time, room, emptyList(), daily))
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm?.createNotificationChannel(NotificationChannel("wmt_alarm", "Alarm", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_ALARM_ROOM
            putExtra(MainActivity.EXTRA_ROOM_CODE, room)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pi = PendingIntent.getActivity(context, 9001, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, "wmt_alarm")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("وقت اتاق فیلم است")
            .setContentText("کد اتاق: $room")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm?.notify(3001, n) }
    }
}

@Composable
fun FriendsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var friends by remember { mutableStateOf(SocialStore.friends(context)) }
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.home_feature_people), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = input, onValueChange = { input = it.take(24) }, singleLine = true, colors = wmtFieldColors(), modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val n = input.trim(); if (n.isNotEmpty() && n !in friends) { friends = friends + n; SocialStore.saveFriends(context, friends) }
                        input = ""
                    }) { Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                }
                friends.forEach { f ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f, color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = { friends = friends - f; SocialStore.saveFriends(context, friends) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = Color.White) } }
    )
}

@Composable
fun AlarmDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var time by remember { mutableStateOf("21:00") }
    var code by remember { mutableStateOf("") }
    var daily by remember { mutableStateOf(true) }
    var alarms by remember { mutableStateOf(SocialStore.alarms(context)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = { Text(stringResource(R.string.alarm_title), color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = time, onValueChange = { time = it.take(5) }, singleLine = true, colors = wmtFieldColors(), modifier = Modifier.weight(1f), placeholder = { Text("21:00") })
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(12) }, singleLine = true, colors = wmtFieldColors(), modifier = Modifier.weight(1f), placeholder = { Text("ABCD-EFGH") })
                }
                Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable { daily = !daily }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(if (daily) stringResource(R.string.alarm_daily) else stringResource(R.string.alarm_once), color = Color.White)
                }
                TextButton(onClick = {
                    val cleanCode = code.uppercase().replace("-", "").trim()
                    if (time.contains(":") && cleanCode.isNotEmpty()) {
                        val item = SocialStore.AlarmInfo(System.currentTimeMillis(), time, cleanCode, SocialStore.friends(context), daily)
                        alarms = alarms + item
                        SocialStore.saveAlarms(context, alarms)
                        SocialStore.schedule(context, item)
                        code = ""
                    }
                }) { Text(stringResource(R.string.alarm_add), color = MaterialTheme.colorScheme.primary) }
                alarms.forEach { a ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${a.time}  ·  ${a.roomCode}", color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = { SocialStore.cancel(context, a); alarms = alarms - a; SocialStore.saveAlarms(context, alarms) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.watch_ok), color = Color.White) } }
    )
}
