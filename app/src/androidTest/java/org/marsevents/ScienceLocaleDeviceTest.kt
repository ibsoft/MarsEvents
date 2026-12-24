package org.marsevents

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipInputStream

class ScienceLocaleDeviceTest {
 @Test fun allChaptersSearchAndSourcesFollowTheEffectiveLocale(){
  val base=InstrumentationRegistry.getInstrumentation().targetContext
  val english=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.ENGLISH)})
  for(language in listOf("en","el","es","fr")){
   val context=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.forLanguageTag(language))})
   val all=mutableListOf<ScienceChapter>()
   for((file,count) in listOf("mars-science.json" to 14,"atlas/polar-science.json" to 8,"atlas/moon-science.json" to 6)){
    val source=readChapters(scienceAsset(english,file));val translated=readChapters(scienceAsset(context,file))
    assertEquals(count,translated.size)
    source.zip(translated).forEach{(a,b)->
     assertEquals(a.id,b.id);assertEquals(a.sources,b.sources);assertEquals(language,b.language)
     assertEquals(a.body.split("\n\n").size,b.body.split("\n\n").size)
     assertTrue(b.markdown().contains(chapterSourcesLabel(language)))
     if(language!="en"){assertNotEquals(a.title,b.title);assertNotEquals(a.body,b.body)}
    };all.addAll(translated)
   }
   val query=when(language){"el"->"ατμοσφαιρα";"es"->"atmosfera";"fr"->"atmosphere";else->"atmosphere"}
   assertTrue("Accent-insensitive search: $language",all.any{scienceMatches(it,query)})
  }
  val unsupported=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.GERMAN)})
  assertEquals("en",scienceLanguage(unsupported));assertEquals(scienceAsset(english,"mars-science.json"),scienceAsset(unsupported,"mars-science.json"))
 }
 @Test fun atlasArchiveContainsSelectedLanguageChaptersAndGuide(){
  val base=InstrumentationRegistry.getInstrumentation().targetContext
  for((language,polar) in listOf("fr" to true,"el" to false,"es" to true)){
   val context=base.createConfigurationContext(Configuration(base.resources.configuration).apply{setLocale(Locale.forLanguageTag(language))})
   val data=loadAtlas(context,polar);val files=mutableMapOf<String,ByteArray>()
   ZipInputStream(atlasZip(context,data,polar).inputStream()).use{zip->while(true){val e=zip.nextEntry?:break;files[e.name]=zip.readBytes()}}
   val name=if(polar)"polar-science.json"else"moon-science.json"
   assertEquals(language,JSONObject(String(checkNotNull(files[name]),Charsets.UTF_8)).getString("language"))
   val guide=String(checkNotNull(files["guide.md"]),Charsets.UTF_8)
   data.chapters.forEach{assertTrue(guide.contains(it.title));assertTrue(guide.contains(it.body))}
   if(polar){assertTrue(guide.contains(if(language=="fr")"Printemps"else"Primavera"));assertFalse(guide.contains("Follow seasonal cap recession"))}
   data.photos.forEach{assertNotNull(files[it.file])}
  }
 }
}
