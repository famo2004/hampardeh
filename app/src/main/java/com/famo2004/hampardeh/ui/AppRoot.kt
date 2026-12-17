package com.famo2004.hampardeh.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.support.SupportScreen
import com.famo2004.hampardeh.ui.theme.AppTheme
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchScreen
import kotlinx.coroutines.delay
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
    data object Support : Screen
    data class Watch(val config: WatchConfig) : Screen
}

@Composable
fun AppRoot() {
    val baseContext = LocalContext.current
    val prefs = remember(baseContext) {
        baseContext.applicationContext.getSharedPreferences("hampardeh_prefs", Context.MODE_PRIVATE)
    }
    var lang by remember { mutableStateOf(prefs.getString("lang", "fa") ?: "fa") }
    val config = remember(lang, baseContext) {
        Configuration(baseContext.resources.configuration).apply {
            val locale = Locale.forLanguageTag(if (lang == "en") "en" else "fa")
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val localizedContext = remember(lang, baseContext, config) {
        baseContext.createConfigurationContext(config)
    }

    // Ask for notification permission once at app start (Android 13+).
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val asked = prefs.getBoolean("notif_asked", false)
            val granted = ContextCompat.checkSelfPermission(
                localizedContext, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!asked && !granted) {
                prefs.edit().putBoolean("notif_asked", true).apply()
                delay(500)
                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides config,
        LocalLayoutDirection provides if (lang == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        AppTheme {
            var screen by remember { mutableStateOf<Screen>(Screen.Home) }
            when (val current = screen) {
                Screen.Home -> HomeScreen(
                    lang = lang,
                    onToggleLang = {
                        val next = if (lang == "fa") "en" else "fa"
                        prefs.edit().putString("lang", next).apply()
                        lang = next
                    },
                    onOpenWatch = { cfg ->
                        android.util.Log.i("WMT", "open watch mode=${cfg.mode}")
                        screen = Screen.Watch(cfg)
                    },
                    onOpenSupport = { screen = Screen.Support }
                )
                Screen.Support -> SupportScreen(onBack = { screen = Screen.Home })
                is Screen.Watch -> WatchScreen(
                    config = current.config,
                    onLeave = { screen = Screen.Home }
                )
            }
        }
    }
}
