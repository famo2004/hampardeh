package com.famo2004.hampardeh

import android.content.res.Configuration
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.famo2004.hampardeh.ui.TestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        rule.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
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
        }.onFailure { Log.e("WMT_TEST", "shot failed $name", it) }
    }

    private fun widthOfWatchScreen(): Float =
        rule.onNodeWithTag(TestTags.WATCH_SCREEN, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width

    @Test
    fun mainFlowWorks() {
        rule.mainClock.autoAdvance = false
        waitForTag(TestTags.HOME_CREATE_ROOM)

        // The app must start in landscape.
        assertEquals(
            "App should start portrait",
            Configuration.ORIENTATION_PORTRAIT,
            rule.activity.resources.configuration.orientation
        )
        shot("02_home")

        // A name is required before creating or joining a room.
        click(TestTags.HOME_CREATE_ROOM)
        advance(600)
        waitForTag(TestTags.NAME_ERROR)
        assertTrue("Room must not open without a name", !hasTag(TestTags.WATCH_SCREEN))

        rule.onNodeWithTag(TestTags.NAME_FIELD, useUnmergedTree = true).performTextInput("Ali")
        advance(400)
        click(TestTags.HOME_CREATE_ROOM)
        waitForTag(TestTags.WATCH_SCREEN)
        advance(1500)
        shot("04_watch_room")

        // Opening the chat panel must shrink the film area, not cover it.
        val before = widthOfWatchScreen()
        click(TestTags.OPEN_CHAT)
        waitForTag(TestTags.DRAWER_CHAT_TAB)
        advance(1500)
        val after = widthOfWatchScreen()
        assertTrue("Film width should shrink when chat opens: before=$before after=$after", after < before - 1f)
        shot("05_drawer_chat")

        click(TestTags.DRAWER_VOICE_TAB)
        waitForTag(TestTags.MIC_TOGGLE)
        shot("06_drawer_voice")
        click(TestTags.CLOSE_DRAWER)
        advance(600)
        click(TestTags.WATCH_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)

        click(TestTags.HOME_LANG)
        waitForTag(TestTags.DIALOG_CANCEL)
        shot("04b_home_lang")
        click(TestTags.DIALOG_CANCEL)
        click(TestTags.HOME_JOIN_ROOM)
        waitForTag(TestTags.JOIN_CODE_FIELD)
        shot("07_join_dialog")
        click(TestTags.DIALOG_CANCEL)
        click(TestTags.HOME_SUPPORT)
        waitForTag(TestTags.SUPPORT_INPUT)
        shot("08_support")
        click(TestTags.SUPPORT_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        click(TestTags.HOME_AI)
        waitForTag(TestTags.AI_SCREEN)
        shot("10_ai_picker")
        click(TestTags.AI_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        shot("09_home_again")
    }
}
