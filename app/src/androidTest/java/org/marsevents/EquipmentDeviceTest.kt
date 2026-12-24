package org.marsevents
import android.graphics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.io.File
class EquipmentDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun createProfilePersistsAndProducesScaledFraming() {
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick();compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Equipment & Mars framing"));compose.onNodeWithText("Equipment & Mars framing").performClick()
  compose.onNodeWithText("Add equipment").performClick()
  val fields=mapOf("Profile name" to "Synthetic rig fixture","Telescope type" to "Synthetic SCT","Aperture · mm" to "200","Native focal length · mm" to "2000","Eyepiece focal length · mm" to "10","Eyepiece apparent field · degrees" to "50","Sensor width · mm" to "12","Sensor height · mm" to "8","Pixel size · µm" to "4")
  fields.forEach{(label,value)->compose.onNodeWithTag("equipment-editor").performScrollToNode(hasText(label));compose.onNodeWithText(label).performTextReplacement(value)}
  compose.onNodeWithTag("equipment-editor").performScrollToNode(hasText("Save equipment"));compose.onNodeWithText("Save equipment").performClick()
  compose.waitUntil(10000){File(ctx.filesDir,"equipment-v1.json").exists()}
  val rigs=EquipmentBackup.decode(File(ctx.filesDir,"equipment-v1.json").readText());val rig=rigs.last{it.name=="Synthetic rig fixture"};assertEquals(200.0,rig.magnification,0.0)
  compose.onNodeWithTag("equipment-list").performScrollToNode(hasText("Download framing · PNG"));compose.waitUntil(15000){compose.onAllNodes(hasText("Download framing · PNG") and isEnabled()).fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Download framing · PNG").assertIsEnabled()
  val g=(MarsScience().geometry(java.time.Instant.parse("2026-12-24T20:00:00Z")) as Calculation.Available).value
  val b=equipmentFrame(rig,g,MarsTexture.load(ctx),true,true,1f,0f,0f)
  for(y in 0 until 900 step 7)for(x in 0 until 900 step 7){val p=b.getPixel(x,y);assertEquals(0,Color.green(p));assertEquals(0,Color.blue(p))};b.recycle()
  compose.activityRule.scenario.recreate()
  compose.waitUntil(15000){compose.onAllNodesWithText("Synthetic rig fixture").fetchSemanticsNodes().isNotEmpty()}
  compose.onAllNodesWithText("Synthetic rig fixture").onFirst().assertExists()
 }
}
