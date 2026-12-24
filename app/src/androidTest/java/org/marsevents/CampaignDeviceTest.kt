package org.marsevents
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.io.File
class CampaignDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun explicitLiveRefreshShowsBulletinAndCachesSource() {
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onAllNodesWithText("Exit red").fetchSemanticsNodes().firstOrNull()?.let{compose.onNodeWithText("Exit red").performClick()}
  compose.onNode(hasText("Mars") and SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Tab)).performClick()
  compose.onNodeWithText("Campaign").performScrollTo().performClick()
  compose.onNodeWithText("Refresh campaign bulletin").performScrollTo().performClick()
  compose.waitUntil(25000){compose.onAllNodesWithText("28-day outlook").fetchSemanticsNodes().isNotEmpty()}
  val i=InstrumentationRegistry.getInstrumentation();val cache=File(i.targetContext.filesDir,"public-comea-v1.json")
  assertTrue(cache.exists());val body=org.json.JSONObject(cache.readText()).getString("body");val bulletin=CampaignContract.decode(body)
  assertTrue(bulletin.days.isNotEmpty());val map=bulletin.maps.values.first()
  val red=campaignMapBitmap(map,true,720)
  for(y in 0 until 720 step 7)for(x in 0 until 720 step 7){val color=red.getPixel(x,y);assertEquals(0,android.graphics.Color.green(color));assertEquals(0,android.graphics.Color.blue(color))};red.recycle()
  compose.onNodeWithText("28-day outlook").performScrollTo();compose.waitForIdle()
  val shot=i.uiAutomation.takeScreenshot();File(i.targetContext.getExternalFilesDir(null),"campaign-screen.png").outputStream().use{shot.compress(Bitmap.CompressFormat.PNG,100,it)};shot.recycle()
 }
}
