package com.famo2004.hampardeh.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SupportAgent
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
import com.famo2004.hampardeh.ui.support.SupportScreen
import com.famo2004.hampardeh.ui.watch.WatchConfig

/** Three top-level tabs: Watch (rooms), AI picker and Support. */
@Composable
fun MainTabs(
    lang: String,
    tab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSetLang: (String) -> Unit,
    onToggleLang: () -> Unit,
    onOpenWatch: (WatchConfig) -> Unit
) {
    BackHandler(enabled = tab != 0) { onBack() }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                1 -> AiScreen(lang = lang, onBack = onBack)
                2 -> SupportScreen(onBack = onBack)
                else -> HomeScreen(
                    lang = lang,
                    onSetLang = onSetLang,
                    onToggleLang = onToggleLang,
                    onOpenWatch = onOpenWatch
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
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_ai), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_AI)
            )
            NavigationBarItem(
                selected = tab == 2,
                onClick = { onTabSelected(2) },
                icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_support), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(TestTags.TAB_SUPPORT)
            )
        }
    }
}
