package org.marsevents
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import org.junit.Rule
import org.junit.Test
class ValidationDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun equipmentRejectsBadFieldsAndClearsCorrectedErrors() {
  compose.waitUntil(20000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick()
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Equipment & Mars framing"))
  compose.onNodeWithText("Equipment & Mars framing").performClick();compose.onNodeWithText("Add equipment").performClick()
  val editor=compose.onNodeWithTag("equipment-editor")
  editor.performScrollToNode(hasText("Save equipment"));compose.onNodeWithText("Save equipment").performClick()
  compose.waitForIdle()
  compose.onNodeWithText("Profile name").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"This field is required."))
  compose.onNodeWithText("Profile name").performTextReplacement("Validation fixture")
  compose.onNodeWithText("Profile name").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
  editor.performScrollToNode(hasText("Aperture · mm"))
  compose.onNodeWithText("Aperture · mm").performTextReplacement("-5")
  compose.onNodeWithText("Aperture · mm").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"Enter a value from 1 to 10000."))
  compose.onNodeWithText("Aperture · mm").performTextReplacement("200")
  compose.onNodeWithText("Aperture · mm").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
  editor.performScrollToNode(hasText("Binning" ,substring=true))
  compose.onNode(hasText("Binning",substring=true) and hasSetTextAction()).performTextReplacement("1.5")
  compose.onNode(hasText("Binning",substring=true) and hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"Enter a whole number."))
 }
 @Test fun siteCoordinatesAndTimeZoneHaveSpecificErrors() {
  compose.waitUntil(20000){compose.onAllNodesWithText("Sites").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Sites").performClick();compose.onNodeWithText("Add site").performClick()
  compose.onNodeWithText("Latitude (−90 to 90°)").performTextReplacement("91")
  compose.onNodeWithText("Latitude (−90 to 90°)").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"Enter a value from -90 to 90."))
  compose.onNodeWithText("Latitude (−90 to 90°)").performTextReplacement("37,9")
  compose.onNodeWithText("Latitude (−90 to 90°)").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
  compose.onNodeWithText("IANA time zone").performScrollTo().performTextReplacement("Athens")
  compose.onNodeWithText("IANA time zone").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"Use a time zone such as Europe/Athens or UTC."))
  compose.onNodeWithText("IANA time zone").performTextReplacement("Europe/Athens")
  compose.onNodeWithText("IANA time zone").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
 }
 @Test fun reminderRejectsMissingTitleAndPastTime() {
  compose.waitUntil(20000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick()
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Observing reminders"))
  compose.onNodeWithText("Observing reminders").performClick()
  compose.onNodeWithText("Reminder title").performTextReplacement("")
  compose.onNodeWithText("Reminder title").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"This field is required."))
  compose.onNodeWithText("Event time · UTC ISO 8601").performTextReplacement("2020-01-01T00:00:00Z")
  compose.onNodeWithText("Event time · UTC ISO 8601").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error,"Choose a time in the future."))
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Schedule observation"))
  compose.onNodeWithText("Schedule observation").performClick()
  compose.onNodeWithText("Minutes before · 0–10080").assertDoesNotExist()
 }
}
