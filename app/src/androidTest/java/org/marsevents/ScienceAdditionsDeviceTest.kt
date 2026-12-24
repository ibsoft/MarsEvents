package org.marsevents
import android.content.res.Configuration
import android.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.Instant
import java.util.Locale
import java.util.zip.ZipInputStream
class ScienceAdditionsDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun localizedGuidesImagesMapsAndArchivesAreConsistent(){
  val base=InstrumentationRegistry.getInstrumentation().targetContext
  for(lang in listOf("en","el","es","fr")){
   val context=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))})
   for(environment in listOf(false,true)){
    val rows=loadLandforms(context,environment);assertEquals(if(environment)5 else 8,rows.size)
    assertTrue(rows.all{it.chapter.language==lang&&it.chapter.body.isNotBlank()&&it.photo.caption.isNotBlank()})
    rows.forEach{r->val b=atlasBitmap(context,r.photo.file);assertTrue(b.width>0&&b.height>0);b.recycle()}
    val entries=mutableListOf<String>();ZipInputStream(landformsZip(context,environment).inputStream()).use{zip->while(true){val e=zip.nextEntry?:break;entries+=e.name;val bytes=zip.readBytes();assertTrue(bytes.isNotEmpty())}}
    assertEquals(if(environment)13 else 19,entries.size)
   }
   val rows=loadLandforms(context);assertEquals("Gale",rows.first{it.chapter.id=="gale"}.roi?.name)
   assertEquals(137.81,rows.first{it.chapter.id=="gale"}.roi!!.longitudeEast,0.0)
   assertTrue(studyRoiCsv(rows).contains("latitude_planetocentric_deg"));assertTrue(studyRoiCsv(rows).contains(",-5.37,137.81,"));assertFalse(studyRoiCsv(rows).contains("\"'-5.37"))
  }
  val map=studyRoiBitmap(base,loadLandforms(base),"olympus",true)
  for(y in 0 until map.height step 31)for(x in 0 until map.width step 37){assertEquals(0,Color.green(map.getPixel(x,y)));assertEquals(0,Color.blue(map.getPixel(x,y)))};map.recycle()
 }
 @Test fun upcomingAlertsIncludeOppositionAndRespectCoverage(){
  val start=Instant.parse("2026-12-24T00:00:00Z")
  val events=(upcomingMarsAlerts(start) as Calculation.Available).value
  assertTrue(events.any{it.kind==SeasonEvent.Kind.OPPOSITION});assertTrue(events.any{it.kind==SeasonEvent.Kind.CLOSEST_APPROACH})
  assertTrue(events.all{it.instant>start&&it.instant<Instant.parse("2029-12-24T00:00:00Z")})
  assertEquals(events.sortedBy{it.instant},events);assertEquals(events.size,events.distinctBy{it.kind to it.instant}.size)
  assertEquals(Calculation.OutOfCoverage,upcomingMarsAlerts(Instant.parse("2051-01-01T00:00:00Z")))
 }
 @Test fun guideSearchMapImageAndAlertsAreReachable(){
  compose.waitUntil(20000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick()
  fun open(label:String){compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(label));compose.onNodeWithText(label).performClick()}
  open("Mountains & regions")
  compose.waitUntil(15000){runCatching{compose.onNodeWithTag("landforms-list").performScrollToNode(hasText("Download guide & images · ZIP"))}.isSuccess}
  compose.onNodeWithTag("landforms-list").performScrollToNode(hasTestTag("landforms-search"))
  compose.onNodeWithTag("landforms-search").performTextReplacement("Olympus")
  compose.onNodeWithTag("landforms-list").performScrollToNode(hasTestTag("landform-olympus"))
  compose.onNodeWithTag("landform-olympus").assertExists()
  compose.onNodeWithTag("landforms-list").performScrollToNode(hasText("Scientific ROIs · map"))
  compose.onAllNodesWithText("Scientific ROIs · map").onFirst().performClick()
  compose.onNodeWithTag("study-roi-map").performScrollToNode(hasText("Download ROI coordinates · CSV"))
  compose.onNodeWithText("Download ROI coordinates · CSV").assertIsEnabled()
  compose.onAllNodesWithText("Close").onLast().performClick();compose.onAllNodesWithText("Close").onLast().performClick()
  open("Mars environment")
  compose.onNodeWithTag("landforms-search").performTextReplacement("Dust devils")
  compose.waitUntil(15000){runCatching{compose.onNodeWithTag("landforms-list").performScrollToNode(hasTestTag("landform-devils"))}.isSuccess}
  compose.onNodeWithTag("landforms-list").performScrollToNode(hasTestTag("landform-devils"));compose.onNodeWithTag("landform-devils").assertExists()
  compose.onAllNodesWithText("Close").onLast().performClick()
  open("Opposition & event alerts")
  compose.waitUntil(60000){runCatching{compose.onNodeWithTag("mars-event-alerts").performScrollToNode(hasTestTag("alert-event-OPPOSITION"))}.isSuccess}
  compose.onNodeWithTag("mars-event-alerts").performScrollToNode(hasTestTag("alert-event-OPPOSITION"))
  compose.onAllNodesWithTag("alert-event-OPPOSITION").onFirst().assertExists()
 }
}
