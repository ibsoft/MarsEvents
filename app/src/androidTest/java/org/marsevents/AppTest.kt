package org.marsevents

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

/** Run against a clean dedicated emulator, English locale. Never resets a physical device. */
class AppTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun manualSiteDrivesRealTonightAndSurvivesRecreation() {
        compose.waitUntil(15000){compose.onAllNodesWithText("Add site").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Add site").performClick()
        compose.onNodeWithText("Site name").performScrollTo().performTextInput("Fixture Athens")
        compose.onNodeWithText("Latitude (−90 to 90°)").performScrollTo().performTextInput("37.9838")
        compose.onNodeWithText("Longitude (−180 to 180°, east +)").performScrollTo().performTextInput("23.7275")
        compose.onNodeWithText("IANA time zone").performScrollTo().performTextReplacement("Europe/Athens")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Tonight").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Set time").performScrollTo().performClick()
        compose.onNodeWithText("UTC").performTextReplacement("2025-01-15T20:00:00Z")
        compose.onNodeWithText("Apply").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("53.9°").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("53.9°").assertIsDisplayed()
        compose.onNodeWithText("Red mode").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Exit red").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Exit red").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
        compose.waitUntil(15000){compose.onAllNodesWithText("Exit red").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Exit red").assertIsDisplayed()
        compose.onNodeWithText("Events").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Mars season").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Mars season").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Download CSV").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Clear visible").performScrollTo().performClick()
        compose.onNodeWithText("Download CSV").assertIsNotEnabled()
        compose.onAllNodesWithText("Download calendar · ICS")[0].assertIsNotEnabled()
        compose.onNodeWithText("Select visible").performClick()
        compose.onNodeWithText("Download CSV").assertIsEnabled()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("season-event-OPPOSITION"))
        compose.onNodeWithTag("season-event-OPPOSITION").assertIsDisplayed()
        compose.onNodeWithText("Mars").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Coordinate schematic").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Coordinate schematic").performClick()
        compose.onNodeWithText("Surface planner").performScrollTo().performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("1. Syrtis Major"))
        compose.onNodeWithText("1. Syrtis Major").assertIsDisplayed()
    }
}
