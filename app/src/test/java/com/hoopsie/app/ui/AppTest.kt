package com.hoopsie.app.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hoopsie.app.MainActivity
import com.hoopsie.app.ui.stitch.STITCH_CANVAS_TAG
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Runs the real app, database included, and plays it like a person would. Pictures land in build/screenshots. */
@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = PHONE)
    fun `stitch a level, find it in drafts, delete it`() {
        waitForText("New project")
        shoot("phone-1-home-empty")
        openTab("Journey")
        waitForText("First stitches")
        shoot("phone-2-journey")
        compose.onNodeWithText("Heart").performClick()

        waitForCanvas()
        shoot("phone-3-stitch-start")
        pinch()
        compose.onNodeWithText("Undo").assertIsNotEnabled()
        shoot("phone-3-zoomed")
        compose.onNodeWithText("Fit").performClick()
        stitchDown()
        compose.onNodeWithText("Undo").assertIsEnabled()
        shoot("phone-4-stitching")

        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()
        openTab("Home")
        waitForText("Drafts")
        shoot("phone-5-home-draft")
        compose.onAllNodesWithContentDescription("Delete draft").onFirst().performScrollTo().performClick()
        compose.onNodeWithText("Delete this draft?").assertIsDisplayed()
        shoot("phone-6-delete")
        compose.onNodeWithText("Delete draft").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Drafts").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `design your own pattern and put it in the journal`() {
        waitForText("New project")
        compose.onNodeWithText("New project").performClick()
        compose.onNodeWithText("Blank cloth").performClick()
        waitForCanvas()
        compose.onNodeWithText("Mirror").performClick()
        compose.onNodeWithText("Fine").performClick()
        stitchDown()
        shoot("phone-7-own-design")
        compose.onNodeWithText("Finish").performClick()
        waitForText("See my journal")
        shoot("phone-8-finished")
        compose.onNodeWithText("See my journal").performClick()
        waitForText("My stitch journal")
        waitForText("My own design")
        shoot("phone-9-journal")
        compose.onNodeWithText("Stitch it for real").performScrollTo().performClick()
        waitForText("Your chart for real fabric")
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Page 1 of the chart").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Your first PDF is free.", substring = true).assertIsDisplayed()
        shoot("phone-13-chart")
        // FileProvider only understands paths with a slash, so this step cannot run on a Windows computer.
        if (File.separatorChar == '/') {
            compose.onNodeWithText("Share").performClick()
            compose.waitUntil(10_000) { shadowOf(compose.activity).peekNextStartedActivity() != null }
            assertEquals(Intent.ACTION_CHOOSER, shadowOf(compose.activity).nextStartedActivity.action)
        }
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()
        waitForText("My stitch journal")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `the chart of a pattern, and unlocking after the free one`() {
        openTab("Patterns")
        waitForText("Little star")
        compose.onNodeWithContentDescription("Fabric chart of Heart").performClick()
        waitForText("Save PDF")
        compose.onNodeWithText("Save PDF").performClick()
        compose.waitForIdle()
        val picker = shadowOf(compose.activity).nextStartedActivity
        assertEquals("heart-chart.pdf", picker.getStringExtra(Intent.EXTRA_TITLE))
        val file = File(compose.activity.cacheDir, "heart.pdf")
        shadowOf(compose.activity).receiveResult(picker, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        waitForText("Your PDF is saved.")
        compose.onNodeWithText("This chart is yours.", substring = true).assertIsDisplayed()
        assertTrue(file.exists())
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()

        waitForText("Little star")
        shoot("phone-14-board")
        compose.onNodeWithContentDescription("Fabric chart of Little star").performClick()
        waitForText("Unlock every PDF")
        compose.onAllNodesWithText("Save PDF").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Page 2 of the chart").assertCountEquals(0)
        shoot("phone-15-locked")
        compose.onNodeWithText("Unlock every PDF").performClick()
        compose.onNodeWithText("Nothing is charged.", substring = true).assertIsDisplayed()
        turn(LANDSCAPE)
        compose.onNodeWithText("Nothing is charged.", substring = true).assertIsDisplayed()
        val picture = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
        File("build/screenshots/landscape-4-unlock.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        turn(PHONE)
        compose.onNodeWithText("Unlock for testing").performClick()
        waitForText("Save PDF")
        compose.onAllNodesWithText("Every design, on real fabric").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()
        waitForText("Little star")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `a locked level asks for buttons`() {
        openTab("Journey")
        waitForText("First stitches")
        compose.onNodeWithText("Little star").performClick()
        compose.onNodeWithText("Level 3 is still locked").assertIsDisplayed()
        compose.onNodeWithText("Open for 10 buttons").assertIsNotEnabled()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Open every pattern").performClick()
        compose.onAllNodesWithText("Open every pattern")[1].performClick()
        waitForText("Everything is open")
        openTab("Patterns")
        waitForText("Saved")
        shoot("phone-10-patterns")
        compose.onNodeWithText("First stitches").performClick()
        compose.onAllNodes(hasScrollToNodeAction())[1].performScrollToNode(hasText("Secret pattern"))
        shoot("phone-11-secret")
        compose.onNodeWithText("Saved").performClick()
        waitForText("No saved patterns yet.", substring = true)
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `a locked pattern says how it opens`() {
        openTab("Patterns")
        waitForText("Little star")
        compose.onNodeWithText("Little star").performClick()
        compose.onNodeWithText("Level 3 is still locked").assertIsDisplayed()
        compose.onNodeWithText("Finish the levels before it", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        waitForText("Saved")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `a pattern with a draft can be continued or started again`() {
        openTab("Patterns")
        waitForText("Heart")
        compose.onNodeWithText("Heart").performClick()
        waitForCanvas()
        stitchDown()
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()

        waitForText("Saved")
        compose.onNodeWithText("Heart").performClick()
        waitForText("Continue your draft?")
        compose.onNodeWithText("Continue").performClick()
        waitForCanvas()
        compose.onAllNodesWithText("0% done").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()

        openTab("Journey")
        waitForText("First stitches")
        compose.onNodeWithText("Heart").performClick()
        waitForText("Continue your draft?")
        compose.onNodeWithText("Start new").performClick()
        waitForCanvas()
        compose.onNodeWithText("0% done").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun `the clock stays readable in dark mode`() {
        waitForText("New project")
        val window = compose.activity.window
        assertTrue(WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `turning the phone keeps the work and gives the cloth the height`() {
        openTab("Journey")
        waitForText("First stitches")
        compose.onNodeWithText("Little star").performClick()
        turn(LANDSCAPE)
        compose.onNodeWithText("Level 3 is still locked").assertIsDisplayed()
        shoot("landscape-1-journey")
        compose.onNodeWithText("Close").performClick()
        turn(PHONE)

        compose.onNodeWithText("Heart").performClick()
        waitForCanvas()
        compose.onNodeWithText("Fine").performClick()
        stitchDown()
        val done = compose.onNodeWithText("% done", substring = true).fetchSemanticsNode().config[SemanticsProperties.Text].first().text

        turn(LANDSCAPE)
        waitForCanvas()
        compose.onNodeWithText(done).assertIsDisplayed()
        compose.onNodeWithText("Medium").assertIsDisplayed()
        compose.onNodeWithText("Undo").assertIsEnabled()
        compose.onNodeWithText("Clear all").assertIsDisplayed()
        val screen = compose.activity.window.decorView.height
        val cloth = compose.onNodeWithTag(STITCH_CANVAS_TAG).fetchSemanticsNode().size.height
        assertTrue("The cloth has $cloth of $screen pixels", cloth > screen * 0.8f)
        shoot("landscape-2-stitch")

        turn(PHONE)
        waitForCanvas()
        compose.onNodeWithText(done).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `turning the phone in the middle of a stroke loses nothing`() {
        openTab("Patterns")
        waitForText("Heart")
        compose.onNodeWithText("Heart").performClick()
        waitForCanvas()
        compose.onNodeWithTag(STITCH_CANVAS_TAG).performTouchInput {
            down(center)
            for (i in 1..8) moveTo(center + Offset(width * 0.03f * i, 0f))
        }
        turn(LANDSCAPE)
        waitForCanvas()
        compose.onAllNodesWithText("0% done").assertCountEquals(0)
        compose.onNodeWithText("Undo").assertIsEnabled()
        compose.onAllNodesWithContentDescription("Back").onFirst().performClick()
        openTab("Home")
        waitForText("Drafts")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `every tool of a blank cloth is on the screen`() {
        waitForText("New project")
        compose.onNodeWithText("New project").performClick()
        compose.onNodeWithText("Blank cloth").performClick()
        waitForCanvas()
        assertToolsFit()
        shoot("phone-12-tools")
        turn(LANDSCAPE)
        waitForCanvas()
        assertToolsFit()
        shoot("landscape-3-blank")
        turn(SMALL_LANDSCAPE)
        waitForCanvas()
        assertToolsFit()
        turn(PHONE, fontScale = 1.5f)
        waitForCanvas()
        assertToolsFit()
        shoot("large-1-blank")
        turn(LANDSCAPE, fontScale = 1.5f)
        waitForCanvas()
        shoot("large-2-landscape")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun `names stay in one piece in large text`() {
        turn(PHONE, fontScale = 1.5f)
        openTab("Journey")
        waitForText("First stitches")
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Butterfly"))
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Butterfly", useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals("Butterfly", layouts.first().let { it.layoutInput.text.substring(0, it.getLineEnd(0)) })
        shoot("large-3-journey")
        openTab("Patterns")
        waitForText("Saved")
        shoot("large-4-patterns")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun `tablet layout`() {
        waitForText("New project")
        shoot("tablet-1-home")
        openTab("Journey")
        waitForText("First stitches")
        compose.onNodeWithText("Open every pattern").performClick()
        compose.onAllNodesWithText("Open every pattern")[1].performClick()
        waitForText("Everything is open")
        shoot("tablet-2-journey")
        openTab("Patterns")
        waitForText("Tea time")
        shoot("tablet-3-patterns")
        compose.onNodeWithText("Little friends").performScrollTo().performClick()
        waitForText("Goose in a hat")
        compose.onNodeWithText("Goose in a hat").performClick()
        waitForCanvas()
        compose.onNodeWithText("Fine").performClick()
        compose.onNodeWithText("Medium").performClick()
        stitchDown()
        shoot("tablet-4-stitch")
    }

    @Test
    @Config(qualifiers = "tr-rTR-$PHONE")
    fun `turkish`() {
        waitForText("Yeni proje")
        shoot("phone-tr-home")
        openTab("Yolculuk")
        waitForText("İlk ilmekler")
        shoot("phone-tr-journey")
    }

    /** Turns the phone, and sets the font size, the way Android does it: with a new activity. */
    private fun turn(qualifiers: String, fontScale: Float = 1f) {
        compose.waitForIdle()
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    private fun assertToolsFit() {
        val width = compose.activity.window.decorView.width
        for (tool in listOf("Undo", "Unpick", "Mirror", "Cloth", "Fit", "Clear all")) {
            val node = compose.onNodeWithText(tool).assertIsDisplayed().fetchSemanticsNode()
            assertTrue("$tool is cut off", node.positionInRoot.x >= 0 && node.positionInRoot.x + node.size.width <= width)
            assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, 1f)
        }
    }

    private fun openTab(label: String) {
        waitForText(label)
        compose.onAllNodesWithText(label).let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
    }

    private fun waitForText(text: String, substring: Boolean = false) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForCanvas() =
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag(STITCH_CANVAS_TAG)).fetchSemanticsNodes().isNotEmpty() }

    /** One long stroke over the left half of the cloth. */
    private fun stitchDown() {
        compose.onNodeWithTag(STITCH_CANVAS_TAG).performTouchInput {
            down(Offset(width * 0.22f, height * 0.36f))
            for (i in 0..24) moveTo(Offset(width * (0.22f + 0.5f * (i % 5) / 4), height * (0.36f + 0.012f * i)))
            up()
        }
        compose.waitForIdle()
    }

    /** Two fingers zoom, and must never leave a stitch behind. */
    private fun pinch() {
        compose.onNodeWithTag(STITCH_CANVAS_TAG).performTouchInput {
            pinch(center + Offset(-40f, 0f), center + Offset(-200f, 0f), center + Offset(40f, 0f), center + Offset(200f, 0f))
        }
        compose.waitForIdle()
    }

    private fun shoot(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val PHONE = "w411dp-h891dp-xhdpi"
        const val LANDSCAPE = "w891dp-h411dp-land-xhdpi"
        // What is left of a phone between the status bar and the navigation bar.
        const val SMALL_LANDSCAPE = "w891dp-h355dp-land-xhdpi"
        const val TABLET = "w1194dp-h834dp-land-hdpi"
    }
}
