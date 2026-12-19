package com.famo2004.hampardeh.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.support.SupportScreen
import com.famo2004.hampardeh.ui.theme.AppTheme
import com.famo2004.hampardeh.ui.watch.ChatHall
import com.famo2004.hampardeh.ui.watch.MiniPlayer
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchScreen
import com.famo2004.hampardeh.ui.watch.WatchViewModel
import com.famo2004.hampardeh.util.AppLanguages
import kotlinx.coroutines.delay
import java.util.Locale

private enum class StageMode { HIDDEN, FULL, MINI }

sealed interface Screen {
    data object Tabs : Screen
    data object Support : Screen
}

@Composable
fun AppRoot() {
    val baseContext = LocalContext.current
    val app = baseContext.applicationContext as Application
    val prefs = remember(baseContext) {
        baseContext.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    var lang by remember { mutableStateOf(prefs.getString("lang", "fa") ?: "fa") }
    val config = remember(lang, baseContext) {
        Configuration(baseContext.resources.configuration).apply {
            val locale = Locale.forLanguageTag(lang)
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localizedContext = remember(lang, baseContext, config) {
        baseContext.createConfigurationContext(config)
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val asked = prefs.getBoolean("notif_asked", false)
            val granted = ContextCompat.checkSelfPermission(localizedContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!asked && !granted) {
                prefs.edit().putBoolean("notif_asked", true).apply()
                delay(500)
                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Tabs) }
    var tab by remember { mutableStateOf(0) }
    var tabHistory by remember { mutableStateOf(listOf<Int>()) }
    var roomVm by remember { mutableStateOf<WatchViewModel?>(null) }
    var stageMode by remember { mutableStateOf(StageMode.HIDDEN) }
    var hallOpen by remember { mutableStateOf(false) }
    val direction = if (AppLanguages.isRtl(lang)) LayoutDirection.Rtl else LayoutDirection.Ltr

    val closeRoom: () -> Unit = {
        runCatching { roomVm?.close() }
        roomVm = null
        stageMode = StageMode.HIDDEN
        hallOpen = false
        screen = Screen.Tabs
        tab = 0
        tabHistory = emptyList()
    }
    val openWatch: (WatchConfig) -> Unit = { cfg ->
        val created = runCatching { WatchViewModel(app, cfg) }.getOrNull()
        if (created != null) {
            runCatching { roomVm?.close() }
            roomVm = created
            stageMode = StageMode.FULL
            hallOpen = false
            screen = Screen.Tabs
        }
    }
    val selectTab: (Int) -> Unit = { next ->
        if (next != tab) {
            tabHistory = (tabHistory + tab).takeLast(20)
            tab = next
        }
    }
    val backInTabs: () -> Unit = {
        if (tabHistory.isNotEmpty()) {
            tab = tabHistory.last()
            tabHistory = tabHistory.dropLast(1)
        } else if (tab != 0) {
            tab = 0
        }
    }

    val content: @Composable () -> Unit = {
        AppTheme {
            Box(Modifier.fillMaxSize()) {
                val vm = roomVm
                if (vm != null) {
                    val rui by vm.ui.collectAsStateWithLifecycle()
                    LaunchedEffect(rui.roomClosed, rui.kicked, stageMode, hallOpen) {
                        if (rui.roomClosed || rui.kicked) {
                            if (stageMode != StageMode.FULL) {
                                val msg = if (rui.kicked) R.string.kicked_text else R.string.room_closed_text
                                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
                                closeRoom()
                            }
                        }
                    }
                }
                if (vm != null && stageMode == StageMode.FULL) {
                    WatchScreen(
                        vm = vm,
                        onLeave = closeRoom,
                        onMinimize = {
                            stageMode = StageMode.MINI
                            hallOpen = true
                            vm.clearUnread()
                        }
                    )
                } else if (vm != null && hallOpen) {
                    ChatHall(
                        vm = vm,
                        onBack = { hallOpen = false },
                        onLeave = closeRoom
                    )
                } else {
                    when (screen) {
                        Screen.Tabs -> MainTabs(
                            lang = lang,
                            tab = tab,
                            onTabSelected = selectTab,
                            onBack = backInTabs,
                            onSetLang = { next ->
                                prefs.edit().putString("lang", next).apply()
                                lang = next
                            },
                            onToggleLang = {
                                val next = if (lang == "fa") "en" else "fa"
                                prefs.edit().putString("lang", next).apply()
                                lang = next
                            },
                            onOpenWatch = openWatch,
                            onOpenSupport = { screen = Screen.Support }
                        )
                        Screen.Support -> SupportScreen(onBack = { screen = Screen.Tabs })
                    }
                }
                if (vm != null && stageMode == StageMode.MINI) {
                    MiniPlayer(
                        vm = vm,
                        onRestore = {
                            stageMode = StageMode.FULL
                            hallOpen = false
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    val activity = baseContext as? ComponentActivity
    if (activity != null) {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides config,
            LocalLayoutDirection provides direction,
            LocalActivityResultRegistryOwner provides activity,
            LocalOnBackPressedDispatcherOwner provides activity,
            content = content
        )
    } else {
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalConfiguration provides config,
            LocalLayoutDirection provides direction,
            content = content
        )
    }
}
