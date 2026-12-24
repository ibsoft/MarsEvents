package org.marsevents
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.*
class ExplorerDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun scienceSearchSeasonsMissionsAndAboutWork(){
  compose.waitUntil(20000){compose.onAllNodesWithText("Mars now").fetchSemanticsNodes().isNotEmpty()}
  compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Mars science, seasons & landings"))
  compose.onNodeWithText("Mars science, seasons & landings").performClick();compose.onNodeWithText("Search every chapter").performTextReplacement("methane")
  compose.onNodeWithText("10 · Habitability and the search for life").assertExists().performClick();compose.onNodeWithText("Science chapter").assertExists();compose.onAllNodesWithText("Close").onLast().performClick()
  compose.onNodeWithText("Seasons").performClick();compose.onNodeWithText("One planet · opposite seasons").assertExists()
  compose.onNodeWithText("Landings").performScrollTo().performClick();compose.waitUntil(20000){compose.onAllNodesWithText("Search missions or landing areas").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Search missions or landing areas").performTextReplacement("Ingenuity");compose.onNodeWithTag("landing-explorer").performScrollToNode(hasText("Flight mission ended"));compose.onNodeWithText("Flight mission ended").assertExists()
  compose.onNodeWithText("About").performScrollTo().performClick();compose.onNodeWithText("IBSoft").assertExists();compose.onNodeWithText("Ioannis A. Bouhras").assertExists()
  compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Buy me a coffee · €4"));compose.onNodeWithText("Buy me a coffee · €4").assertIsEnabled()
 }
 @Test fun weatherBackgroundNeverPaintsOutsideChart(){
  val b=Bitmap.createBitmap(1400,1100,Bitmap.Config.ARGB_8888);val c=Canvas(b);val sentinel=Color.rgb(37,71,103);c.drawColor(sentinel);c.translate(120f,170f)
  val hours=(0..23).map{WeatherHour(Instant.parse("2026-12-24T00:00:00Z").plusSeconds(it*3600L),mapOf("cloud_cover" to 20.0,"temperature_2m" to 5.0))}
  drawWeatherCharts(c,hours,250,ZoneOffset.UTC,false,0)
  for((x,y) in listOf(10 to 10,1300 to 900,100 to 300,600 to 1000))assertEquals("Chart leaked into surrounding screen",sentinel,b.getPixel(x,y));assertNotEquals(sentinel,b.getPixel(130,180));b.recycle()
 }
}
