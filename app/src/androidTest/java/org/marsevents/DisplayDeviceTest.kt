package org.marsevents
import android.graphics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.*
import java.io.File
class DisplayDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun moonOverlayAndForecastChartsRenderInNormalAndRedModes() {
  val time=Instant.parse("2026-12-24T20:00:00Z");val g=(MarsScience().geometry(time) as Calculation.Available).value
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  for(red in listOf(false,true)) {
   val normal=animationFrame(g,null,red,true,0f,false,1f,false,0f,0f,moons=false)
   val moons=animationFrame(g,null,red,true,0f,false,1f,false,0f,0f,moons=true)
   assertFalse(normal.sameAs(moons));assertNotNull(moonOverlay(g))
   if(red)for(y in 0 until moons.height step 3)for(x in 0 until moons.width step 3){val p=moons.getPixel(x,y);assertEquals(0,Color.green(p));assertEquals(0,Color.blue(p))}
   if(!red)File(ctx.getExternalFilesDir(null),"mars-moons-export.png").outputStream().use{moons.compress(Bitmap.CompressFormat.PNG,100,it)}
   normal.recycle();moons.recycle()
  }
  // Deliberately synthetic visual fixture tests missing values and red-mode channels, never production weather.
  val hours=(0..23).map{i->WeatherHour(time.plusSeconds(i*3600L),mapOf("cloud_cover" to i*4.0,"temperature_2m" to (i-10.0),"dew_point_2m" to (i-13.0),"wind_speed_250hPa" to if(i==12)null else 25.0))}
  val bitmap=Bitmap.createBitmap(1000,640,Bitmap.Config.ARGB_8888);drawWeatherCharts(Canvas(bitmap),hours,250,ZoneOffset.UTC,true,12)
  for(y in 0 until 640 step 5)for(x in 0 until 1000 step 5){val p=bitmap.getPixel(x,y);assertEquals(0,Color.green(p));assertEquals(0,Color.blue(p))};bitmap.recycle()
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNode(hasText("Mars") and SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role,androidx.compose.ui.semantics.Role.Tab)).performClick()
  compose.onNodeWithText("Phobos & Deimos · orbit overview").assertExists()
  compose.waitForIdle()
  val shot=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(ctx.getExternalFilesDir(null),"mars-moons-screen.png").outputStream().use{shot.compress(Bitmap.CompressFormat.PNG,100,it)};shot.recycle()
 }
}
