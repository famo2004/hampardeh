package com.famo2004.hampardeh.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.famo2004.hampardeh.R
import com.famo2004.hampardeh.ui.ai.AiScreen
import com.famo2004.hampardeh.ui.home.HomeScreen
import com.famo2004.hampardeh.ui.watch.WatchConfig

/** Two main tabs: Watch and Film picker; Support/settings open from the home settings sheet. */
@Composable
fun MainTabs(
    lang: String,
    tab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSetLang: (String) -> Unit,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit,
    onOpenSupport: () -> Unit
) {
    BackHandler(enabled = tab != 0) { onBack() }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                1 -> AiScreen(lang = lang, onBack = onBack)
                else -> HomeScreen(
                    lang = lang,
                    onSetLang = onSetLang,
                    onToggleLang = onToggleLang,
                    onOpenWatch = onOpenWatch,
                    onOpenSupport = onOpenSupport
                )
            }
        }
        NavigationBar {
            NavigationBarItem(
                selected = tab == 0,
                onClick = { onTabSelected(0) },
                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_watch), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_WATCH)
            )
            NavigationBarItem(
                selected = tab == 1,
                onClick = { onTabSelected(1) },
                icon = { Icon(Icons.Rounded.Movie, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_ai), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_AI)
            )
        }
    }
}
