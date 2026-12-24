package org.marsevents

import android.content.res.Configuration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipInputStream

class FullLocaleDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun allLocalizedResourcesAndCataloguesAreComplete(){
  val base=InstrumentationRegistry.getInstrumentation().targetContext
  fun context(lang:String)=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.forLanguageTag(lang))})
  val english=context("en")
  for(lang in listOf("el","es","fr")){
   val c=context(lang)
   R.string::class.java.fields.filter{it.name.startsWith("ui_")||it.name.startsWith("extra_")||it.name.startsWith("validation_")}.forEach{field->
    val id=field.getInt(null);val source=english.getString(id)
    val count=Regex("%(\\d+)\\\$s").findAll(source).map{it.groupValues[1].toInt()}.maxOrNull()?:0
    val translated=AppText.inContext(c,id,*Array(count){"42"})
    assertTrue("Empty ${field.name}: $lang",translated.isNotBlank())
    assertFalse("Unexpanded ${field.name}: $lang",Regex("%\\d+\\\$s").containsMatchIn(translated))
   }
   for(polar in listOf(true,false)){
    val a=loadAtlas(english,polar);val b=loadAtlas(c,polar)
    a.photos.zip(b.photos).forEach{(x,y)->assertEquals(x.id,y.id);assertEquals(x.credit,y.credit);assertEquals(x.source,y.source);assertEquals(x.file,y.file);assertNotEquals(x.title,y.title);assertNotEquals(x.caption,y.caption);assertNotEquals(x.date,y.date)}
    a.rois.zip(b.rois).forEach{(x,y)->assertEquals(x.latitude,y.latitude,0.0);assertEquals(x.longitudeEast,y.longitudeEast,0.0);assertEquals(x.source,y.source);assertNotEquals(x.note,y.note);assertNotEquals(x.season,y.season)}
    val files=mutableMapOf<String,String>()
    ZipInputStream(atlasZip(c,b,polar).inputStream()).use{z->while(true){val e=z.nextEntry?:break;val bytes=z.readBytes();if(e.name.endsWith(".json"))files[e.name]=String(bytes,Charsets.UTF_8)}}
    assertEquals(lang,JSONObject(checkNotNull(files["atlas-images.json"])).getString("language"))
    if(polar)assertEquals(lang,JSONObject(checkNotNull(files["polar-rois.json"])).getString("language"))
   }
   val original=missionCatalogue(scienceAsset(english,"mars-missions.json"));val translated=missionCatalogue(scienceAsset(c,"mars-missions.json"))
   assertEquals(15,translated.size)
   original.zip(translated).forEach{(x,y)->assertEquals(x.id,y.id);assertEquals(x.lat,y.lat);assertEquals(x.lon,y.lon);assertEquals(x.date,y.date);assertEquals(x.source,y.source);assertNotEquals(x.status,y.status);assertNotEquals(x.detail,y.detail)}
  }
 }
 @Test fun profileLanguageAppliesToSeasonsPolarRegionsAndImageDetails(){
  val instrumentation=InstrumentationRegistry.getInstrumentation();val original=AppLanguage.selected(instrumentation.targetContext)
  try{
   instrumentation.runOnMainSync{AppLanguage.choose(instrumentation.targetContext,"en")}
   compose.waitUntil(20000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
   compose.onAllNodesWithText("More").onLast().performClick()
   var selected="English"
   for((tag,name) in listOf("el" to "Ελληνικά","es" to "Español","fr" to "Français")){
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(selected))
    compose.onNodeWithText(selected).performClick();compose.onNodeWithText(name).performClick()
    compose.waitUntil(20000){compose.activity.resources.configuration.locales[0].language==tag}
    compose.waitForIdle()
    fun label(id:Int)=compose.activity.getString(id)
    val entry=label(R.string.science_entry)
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(entry))
    compose.onNodeWithText(entry).performClick()
    compose.onNodeWithText(label(R.string.science_seasons_tab)).performScrollTo().performClick()
    compose.onNodeWithText(label(R.string.ui_284)).assertExists()
    compose.onNodeWithTag("season-guide").performScrollToNode(hasText(label(R.string.ui_270)))
    compose.onNodeWithText(label(R.string.ui_270)).assertExists()
    compose.onNodeWithText(label(R.string.science_polar_tab)).performScrollTo().performClick()
    compose.waitUntil(20000){compose.onAllNodesWithText(label(R.string.ui_608)).fetchSemanticsNodes().isNotEmpty()}
    val atlas=loadAtlas(compose.activity,true)
    compose.onNodeWithTag("polar-map-list").performScrollToNode(hasText(atlas.rois.first().note))
    compose.onNodeWithText(atlas.rois.first().note).assertExists()
    compose.onAllNodesWithText(label(R.string.science_seasons_tab)).onLast().performScrollTo().performClick()
    compose.onNodeWithText(label(R.string.ui_640)).assertExists()
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(label(R.string.ui_632)))
    compose.onNodeWithText(label(R.string.ui_632)).assertExists()
    compose.onNodeWithText(label(R.string.atlas_images_tab)).performScrollTo().performClick()
    val photo=atlas.photos.first()
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(photo.title))
    compose.onNodeWithText(photo.title).performClick()
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(photo.caption))
    compose.onAllNodesWithText(photo.caption).onLast().assertExists()
    compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(label(R.string.ui_600)))
    compose.onNodeWithText(label(R.string.ui_600)).assertIsEnabled()
    compose.onAllNodesWithText(label(R.string.close)).onLast().performClick()
    compose.onAllNodesWithText(label(R.string.close)).onLast().performClick()
    selected=name
   }
  }finally{instrumentation.runOnMainSync{AppLanguage.choose(instrumentation.targetContext,original)}}
 }
}
