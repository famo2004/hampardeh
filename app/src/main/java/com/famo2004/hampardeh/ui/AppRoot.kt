package com.famo2004.hampardeh.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.theme.AppTheme
import com.famo2004.hampardeh.ui.watch.WatchConfig
import com.famo2004.hampardeh.ui.watch.WatchScreen
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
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
                    onOpenWatch = { cfg -> screen = Screen.Watch(cfg) }
                )
                is Screen.Watch -> WatchScreen(
                    config = current.config,
                    onLeave = { screen = Screen.Home }
                )
            }
        }
    }
}
