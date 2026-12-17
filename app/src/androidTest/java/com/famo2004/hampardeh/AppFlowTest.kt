package com.famo2004.hampardeh

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.famo2004.hampardeh.ui.TestTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun advance(ms: Long = 300) {
        runCatching { rule.mainClock.advanceTimeBy(ms) }
            .onFailure { Log.e("WMT_TEST", "advance failed", it) }
        Thread.sleep(60)
    }

    private fun hasTag(tag: String): Boolean =
        runCatching {
            rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)

    private fun waitForTag(tag: String, timeoutMs: Long = 9000) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            advance(200)
            if (hasTag(tag)) return
        }
        rule.onNodeWithTag(tag, useUnmergedTree = true).assertExists()
    }

    private fun click(tag: String) {
        waitForTag(tag)
        val node = rule.onNodeWithTag(tag, useUnmergedTree = true)
        runCatching { node.performScrollTo() }
        advance(100)
        node.performClick()
        advance(500)
    }

    private fun shot(name: String) {
        runCatching {
            advance(200)
            val inst = InstrumentationRegistry.getInstrumentation()
            val bitmap = inst.uiAutomation.takeScreenshot() ?: return@runCatching
            val ctx = inst.targetContext
            val dir = File(ctx.getExternalMediaDirs().firstOrNull() ?: ctx.filesDir, "").apply { mkdirs() }
            FileOutputStream(File(dir, "$name.png")).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Log.i("WMT_TEST", "shot saved: ${File(dir, "$name.png").absolutePath}")
        }.onFailure { Log.e("WMT_TEST", "shot failed $name", it) }
    }

    private fun dumpTree(label: String) {
        val tree = runCatching { rule.onRoot(useUnmergedTree = true).printToString(maxDepth = 14) }
            .getOrElse { "printToString failed: $it" }
        Log.i("WMT_TEST", "TREE $label\n$tree")
    }

    @Test
    fun mainFlowWorks() {
        rule.mainClock.autoAdvance = false
        waitForTag(TestTags.HOME_CREATE_ROOM)
        shot("02_home")
        click(TestTags.HOME_CREATE_ROOM)
        advance(2500)
        shot("03_after_create")
        waitForTag(TestTags.WATCH_SCREEN)
        advance(1500)
        shot("04_watch_room")
        click(TestTags.OPEN_CHAT)
        waitForTag(TestTags.DRAWER_CHAT_TAB)
        shot("05_drawer_chat")
        click(TestTags.DRAWER_VOICE_TAB)
        waitForTag(TestTags.MIC_TOGGLE)
        shot("06_drawer_voice")
        click(TestTags.CLOSE_DRAWER)
        advance(500)
        click(TestTags.WATCH_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        click(TestTags.HOME_LANG)
        shot("04b_home_lang")
        click(TestTags.HOME_JOIN_ROOM)
        waitForTag(TestTags.JOIN_CODE_FIELD)
        shot("07_join_dialog")
        click(TestTags.DIALOG_CANCEL)
        click(TestTags.HOME_SUPPORT)
        waitForTag(TestTags.SUPPORT_INPUT)
        shot("08_support")
        click(TestTags.SUPPORT_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        shot("09_home_again")
    }
}
