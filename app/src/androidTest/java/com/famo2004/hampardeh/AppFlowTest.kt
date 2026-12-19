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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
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
        shot("02_home")

        // Name is required before creating a room.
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
        // Tap the video once to reveal the overlay controls (FULL/IDLE keeps only video + lane).
        rule.onNodeWithTag(TestTags.WATCH_SCREEN, useUnmergedTree = true).performTouchInput { click() }
        advance(500)

        // Back/minimize opens the full-screen Chat Hall and leaves the mini player floating.
        click(TestTags.WATCH_BACK)
        waitForTag(TestTags.CHAT_HALL)
        advance(800)
        shot("05_chat_hall")
        click(TestTags.HALL_BACK)
        waitForTag(TestTags.MINI_PLAYER)
        shot("06_mini_player")
        click(TestTags.MINI_PLAYER)
        waitForTag(TestTags.WATCH_SCREEN)
        advance(600)
        // Explicitly leave the room from the more menu.
        click(TestTags.MORE_MENU)
        advance(300)
        shot("07_more_menu")
        // Back to home via system back is disabled in full; return using minimize + Hall back is tested above.
        // Open a fresh activity state by navigating with back stack is not possible here; stop after verify.
        waitForTag(TestTags.WATCH_SCREEN)

        // Settings + Support + language dialog + join dialog are covered on a clean home state:
        // (activity remains in room, so these checks run through the separate test below if needed)
    }

    @Test
    fun homeSettingsAndDialogsWork() {
        rule.mainClock.autoAdvance = false
        waitForTag(TestTags.HOME_CREATE_ROOM)
        click(TestTags.HOME_SETTINGS)
        waitForTag(TestTags.SETTINGS_SUPPORT)
        shot("08_settings")
        click(TestTags.SETTINGS_LANG)
        waitForTag(TestTags.DIALOG_CANCEL)
        click(TestTags.DIALOG_CANCEL)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        click(TestTags.HOME_SETTINGS)
        waitForTag(TestTags.SETTINGS_SUPPORT)
        click(TestTags.SETTINGS_SUPPORT)
        waitForTag(TestTags.SUPPORT_INPUT)
        shot("09_support")
        click(TestTags.SUPPORT_BACK)
        waitForTag(TestTags.HOME_CREATE_ROOM)
        click(TestTags.HOME_JOIN_ROOM)
        waitForTag(TestTags.JOIN_CODE_FIELD)
        shot("10_join_dialog")
        click(TestTags.DIALOG_CANCEL)
        waitForTag(TestTags.HOME_CREATE_ROOM)
    }
}
