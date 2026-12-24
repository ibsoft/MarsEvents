package org.marsevents

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

class MoonScreenTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun bundledMoonDataRendersAndPlannerHasElongations() {
        compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
        compose.onAllNodesWithText("Exit red").fetchSemanticsNodes().firstOrNull()?.let{compose.onNodeWithText("Exit red").performClick()}
        compose.onNodeWithText("Set time").performScrollTo().performClick()
        compose.onNodeWithText("UTC").performTextReplacement("2026-12-23T20:00:00Z")
        compose.onNodeWithText("Apply").performClick()
        compose.onNode(hasText("Mars") and SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Tab)).performClick()
        compose.onNodeWithText("Moons").performScrollTo().performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Phobos & Deimos"))
        compose.waitUntil(15000){compose.onAllNodesWithText("Phobos ·",substring=true).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Phobos & Deimos").assertIsDisplayed()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        compose.waitForIdle();instrumentation.waitForIdleSync();Thread.sleep(250)
        val bitmap=instrumentation.uiAutomation.takeScreenshot()
        File(instrumentation.targetContext.getExternalFilesDir(null),"moon-screen.png").outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
        bitmap.recycle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Greatest elongations this night"))
        compose.onNodeWithText("Greatest elongations this night").assertIsDisplayed()
    }
}
