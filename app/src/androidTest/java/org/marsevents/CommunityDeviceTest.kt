package org.marsevents
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import org.marsevents.core.*
class CommunityDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun liveReadOnlyMapAndStatisticsOfferDownloads() {
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick()
  compose.onNodeWithText("Observing community & statistics").performScrollTo().performClick()
  compose.onNodeWithText("Refresh public map").performClick()
  compose.waitUntil(25000){compose.onAllNodesWithText("grouped places",substring=true).fetchSemanticsNodes().isNotEmpty()}
  val i=InstrumentationRegistry.getInstrumentation();val cache=File(i.targetContext.filesDir,"public-community-sites-v1.json")
  val snapshot=CommunityContract.sites(org.json.JSONObject(cache.readText()).getString("body"));assertTrue(snapshot.sites.isNotEmpty())
  compose.waitForIdle();val shot=i.uiAutomation.takeScreenshot();File(i.targetContext.getExternalFilesDir(null),"community-screen.png").outputStream().use{shot.compress(Bitmap.CompressFormat.PNG,100,it)};shot.recycle()
  compose.onNodeWithTag("community-list").performScrollToNode(hasText("Download public sites · CSV"))
  compose.onNodeWithText("Download public sites · CSV").assertIsEnabled()
  compose.onNodeWithTag("community-list").performScrollToNode(hasText("Refresh visit statistics"))
  compose.onNodeWithText("Refresh visit statistics").performClick()
  compose.waitUntil(25000){compose.onAllNodesWithText("Counter available since",substring=true).fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithTag("community-list").performScrollToNode(hasText("Download visit statistics · CSV"))
  compose.onNodeWithText("Download visit statistics · CSV").assertIsEnabled()
  val outline=i.targetContext.assets.open("world-outline.json").bufferedReader().use{worldOutline(it.readText())};val red=communityMapBitmap(outline,snapshot.grouped(),true,400)
  for(y in 0 until 200 step 3)for(x in 0 until 400 step 3){val p=red.getPixel(x,y);assertEquals(0,android.graphics.Color.green(p));assertEquals(0,android.graphics.Color.blue(p))};red.recycle()
 }
}
