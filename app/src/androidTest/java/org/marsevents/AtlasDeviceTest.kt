package org.marsevents
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.util.zip.ZipInputStream
class AtlasDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun polarAndMoonNavigationSearchImagesAndDownloads(){
  compose.waitUntil(20000){compose.onAllNodesWithText("Mars now").fetchSemanticsNodes().isNotEmpty()}
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Mars science, seasons & landings"))
  compose.onNodeWithText("Mars science, seasons & landings").performClick()
  compose.onNodeWithText("Polar caps").performScrollTo().performClick()
  compose.waitUntil(20000){compose.onAllNodesWithText("North pole").fetchSemanticsNodes().isNotEmpty()}
  val northDescription="North polar MOLA terrain map with numbered regions; coordinates listed below"
  compose.waitUntil(20000){compose.onAllNodesWithContentDescription(northDescription).fetchSemanticsNodes().isNotEmpty()}
  val before=compose.onNodeWithTag("polar-map-list").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
  compose.onNodeWithContentDescription(northDescription).performTouchInput{swipeUp()}
  val after=compose.onNodeWithTag("polar-map-list").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
  assertTrue("Unzoomed image must allow page scrolling: $before -> $after",after>before)
  compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText("Selected ROI · Chasma Boreale"))
  compose.onNodeWithText("Selected ROI · Chasma Boreale").assertIsDisplayed()
  compose.onNodeWithTag("polar-map-list").performScrollToIndex(0)
  compose.onNodeWithText("South pole").performClick()
  val southDescription="South polar MOLA terrain map with numbered regions; coordinates listed below"
  compose.waitUntil(20000){compose.onAllNodesWithContentDescription(southDescription).fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithContentDescription(southDescription).performTouchInput{click(androidx.compose.ui.geometry.Offset(width*.5626f,height*.5157f))}
  compose.waitUntil(20000){compose.onAllNodesWithContentDescription(southDescription).fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithContentDescription(southDescription).performTouchInput{swipeUp()}
  compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText("Selected ROI · HiRISE spring dust fans"))
  compose.onNodeWithText("Selected ROI · HiRISE spring dust fans").assertIsDisplayed()
  compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText("Search polar regions"))
  compose.onNodeWithText("Search polar regions").performTextReplacement("fans")
  compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText("5 · HiRISE spring dust fans"))
  compose.onNodeWithText("5 · HiRISE spring dust fans").performClick()
  compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText("Selected ROI · HiRISE spring dust fans"))
  compose.onNodeWithText("Selected ROI · HiRISE spring dust fans").assertExists()
  compose.onNodeWithText("Observe").performScrollTo().performClick()
  compose.onNodeWithText("Search atlas chapters").performTextReplacement("telescope")
  compose.onNodeWithText("Telescope checklist").assertExists()
  compose.onNodeWithText("Images").performScrollTo().performClick()
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("North cap through the seasons"))
  compose.onNodeWithText("North cap through the seasons").performClick()
  compose.onAllNodesWithText("Close").onLast().performClick()
  compose.onNodeWithText("Downloads").performScrollTo().performClick()
  compose.onNodeWithText("Download complete atlas · ZIP").assertIsEnabled().performClick()
  saveArchiveThroughPicker()
  compose.onNodeWithText("Moons").performScrollTo().performClick()
  compose.waitUntil(20000){compose.onAllNodesWithText("Search atlas chapters").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Search atlas chapters").performTextReplacement("Stickney")
  compose.onNodeWithText("Phobos · the inner moon").assertExists()
  compose.onNodeWithText("Read chapter").performClick()
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Scientific sources"))
  compose.onNodeWithText("Scientific sources").assertExists()
 }
 @Test fun bundledMapsImagesAndArchivesAreValid(){
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  for(polar in listOf(true,false)){
   val d=loadAtlas(context,polar);assertTrue(d.chapters.size>=5);assertTrue(d.photos.size>=2)
   for(p in d.photos){val b=atlasBitmap(context,p.file);assertTrue(b.width>100&&b.height>100);b.recycle()}
   val names=mutableSetOf<String>();var total=0
   ZipInputStream(atlasZip(context,d,polar).inputStream()).use{z->while(true){val e=z.nextEntry?:break;assertTrue(names.add(e.name));val bytes=z.readBytes();assertTrue(bytes.isNotEmpty());total+=bytes.size}}
   assertTrue(total>100000);assertTrue("guide.md" in names);d.photos.forEach{assertTrue(it.file in names)}
   if(polar){assertTrue("north-map.png" in names);assertTrue("south-map.png" in names);assertEquals(5,d.rois.size);assertTrue(roiCsv(d.rois).contains("-85.4"))}
  }
 }

 private fun saveArchiveThroughPicker(){
  val instrumentation=InstrumentationRegistry.getInstrumentation();val automation=instrumentation.uiAutomation
  automation.serviceInfo=automation.serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS}
  fun all(node:AccessibilityNodeInfo?):List<AccessibilityNodeInfo> = if(node==null)emptyList()else listOf(node)+(0 until node.childCount).flatMap{all(node.getChild(it))}
  val deadline=System.currentTimeMillis()+30000;var picker:AccessibilityNodeInfo?=null
  while(System.currentTimeMillis()<deadline){val root=automation.rootInActiveWindow;if(root?.packageName?.toString()?.contains("documentsui")==true){picker=root;break};Thread.sleep(100)}
  assertNotNull("Android archive save dialog",picker)
  val name="MarsEvents-polar-test-${System.currentTimeMillis()}.zip"
  val field=all(picker).firstOrNull{it.isEditable};assertNotNull(field)
  assertTrue(field!!.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply{putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,name)}))
  val save=all(automation.rootInActiveWindow).firstOrNull{it.text?.toString()?.equals("save",true)==true&&it.isClickable};assertNotNull(save);assertTrue(save!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
  compose.waitUntil(15000){compose.onAllNodesWithText("File saved.").fetchSemanticsNodes().isNotEmpty()}
  instrumentation.sendStatus(2,Bundle().apply{putString("atlasExport",name)})
 }
}
