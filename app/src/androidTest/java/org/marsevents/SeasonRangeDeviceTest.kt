package org.marsevents
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
class SeasonRangeDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun wholeSeasonCanComputeAndSelectExports() {
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Events").performClick()
  compose.onNodeWithText("2026–2027 season").performScrollTo().performClick()
  compose.waitUntil(120000){compose.onNodeWithTag("night-planner").fetchSemanticsNode().config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.StateDescription){""}=="Ready 273"}
  compose.onNodeWithTag("night-planner").performScrollToNode(hasText("273 selected nights"))
  compose.onNodeWithText("273 selected nights").assertExists()
  compose.onNodeWithText("Clear selection").performScrollTo().performClick()
  compose.onNodeWithText("0 selected nights").assertExists()
  compose.onNodeWithText("Select shown nights").performClick()
  compose.onNodeWithTag("night-planner").performScrollToNode(hasText("Remind selected windows"))
  compose.onNodeWithText("Remind selected windows").assertIsEnabled()
 }
}
