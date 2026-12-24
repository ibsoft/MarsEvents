package org.marsevents

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.text.Normalizer
import java.util.Locale
import kotlin.math.floor

internal data class ScienceChapter(val id:String,val title:String,val summary:String,val body:String,val sources:List<String>,val language:String="en") {
 fun markdown()="# $title\n\n$summary\n\n$body\n\n${chapterSourcesLabel(language)}\n"+sources.joinToString("\n"){"- $it"}+"\n"
}
internal fun foldSearch(s:String)=Normalizer.normalize(s,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT)
internal fun scienceMatches(c:ScienceChapter,q:String):Boolean {val hay=foldSearch(c.title+" "+c.summary+" "+c.body);return foldSearch(q).split(Regex("\\s+")).filter{it.isNotBlank()}.all{it in hay}}
internal fun readChapters(text:String):List<ScienceChapter> {val root=JSONObject(text);val a=root.getJSONArray("chapters");return (0 until a.length()).map{i->val o=a.getJSONObject(i);val s=o.getJSONArray("sources");ScienceChapter(o.getString("id"),o.getString("title"),o.getString("summary"),o.getString("body"),(0 until s.length()).map{s.getString(it)},root.optString("language","en"))}}
@Composable internal fun marsNow():Instant {
 val owner=LocalLifecycleOwner.current
 return produceState(Instant.now(),owner){owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){while(isActive){value=Instant.now();delay(10000)}}}.value
}
@Composable internal fun MarsNowCard() {
 val now=marsNow();val cal=remember(now){MarsCalendar.at(now)};val msd=remember(now){MarsCalendar.solDate(now)};val year=remember(now){MarsCalendar.yearDate(now)};var open by rememberSaveable{mutableStateOf(false)}
 Card(Modifier.fillMaxWidth().testTag("mars-now"),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){
  Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){Icon(painterResource(R.drawable.nav_mars),null,Modifier.size(24.dp));Spacer(Modifier.width(10.dp));Text("Mars now",style=MaterialTheme.typography.titleLarge)}
   Text(year?.let{"Sol ${it.solOfYear} · Mars Year ${it.year}"} ?: "Mars calendar date unavailable",style=MaterialTheme.typography.headlineMedium)
   Text("Continuous Mars Sol Date (MSD) ${number(msd,3)} · MTC ${"%02d:%02d".format(Locale.ROOT,cal.airyMeanHours.toInt(),((cal.airyMeanHours%1)*60).toInt())}",style=MaterialTheme.typography.bodyMedium)
   Text("North · ${MarsCalendar.hemisphereSeason(cal.solarLongitude,true)}\nSouth · ${MarsCalendar.hemisphereSeason(cal.solarLongitude,false)}",style=MaterialTheme.typography.titleMedium)
   Text("Ls ${number(cal.solarLongitude,2)}° · current clock, independent of the selected observing time",style=MaterialTheme.typography.bodySmall)
   Text("A Martian year is about 668.6 sols. Here, Sol 1 starts at northern spring equinox. MSD counts continuously across years; rover mission sols start at landing.",style=MaterialTheme.typography.bodySmall)
   TextButton(onClick={open=true}){Text("Seasons & what to expect")}
  }
 }
 if(open)ScienceDialog("Mars seasons",{open=false}){SeasonGuide()}
}
@Composable internal fun ScienceDialog(title:String,onClose:()->Unit,content:@Composable ()->Unit){
 Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
  Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().systemBarsPadding()){
   Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Text(title,style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f));TextButton(onClick=onClose){Text(stringResource(R.string.close))}}
   Box(Modifier.weight(1f)){content()}
  }}
 }
}
@Composable internal fun ExploreScreen(red:Boolean) {
 var section by rememberSaveable{mutableIntStateOf(0)}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   listOf(R.string.science_library_tab,R.string.science_seasons_tab,R.string.science_polar_tab,R.string.science_moons_tab,R.string.science_landings_tab,R.string.science_about_tab).forEachIndexed{i,t->FilterChip(section==i,{section=i},label={Text(stringResource(t))})}
  }
  Box(Modifier.weight(1f)){when(section){0->ScienceLibrary();1->SeasonGuide();2->ScienceAtlas(true,red);3->ScienceAtlas(false,red);4->LandingExplorer(red);else->AboutMarsEvents(red)}}
 }
}
@Composable internal fun ExploreEntry(red:Boolean) {
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction(stringResource(R.string.science_entry),R.drawable.nav_mars,onClick={open=true})
 if(open)ScienceDialog(stringResource(R.string.science_explore_title),{open=false}){ExploreScreen(red)}
}
@Composable private fun ScienceLibrary(){
 val context=LocalContext.current;var chapters by remember{mutableStateOf<List<ScienceChapter>>(emptyList())};var failed by remember{mutableStateOf(false)};var query by rememberSaveable{mutableStateOf("")};var selected by rememberSaveable{mutableStateOf<String?>(null)}
 LaunchedEffect(context){try{chapters=withContext(Dispatchers.IO){readChapters(scienceAsset(context,"mars-science.json"))}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
 val guideHeading=stringResource(R.string.science_guide_heading);val guideReviewed=stringResource(R.string.science_reviewed,"2026-12-24")
 val shown=remember(chapters,query){chapters.filter{scienceMatches(it,query)}}
 LazyColumn(Modifier.testTag("science-library"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Text(stringResource(R.string.science_library_title),style=MaterialTheme.typography.headlineMedium);Text(stringResource(R.string.science_intro),style=MaterialTheme.typography.bodySmall)}
  item{OutlinedTextField(query,{query=it.take(200)},label={Text(stringResource(R.string.science_search))},modifier=Modifier.fillMaxWidth(),singleLine=true,trailingIcon={if(query.isNotBlank())TextButton(onClick={query=""}){Text(stringResource(R.string.science_clear))}})}
  item{Text(stringResource(R.string.science_count,shown.size),style=MaterialTheme.typography.labelLarge)}
  if(failed)item{Text(stringResource(R.string.science_failed),color=MaterialTheme.colorScheme.error)}
  if(chapters.isEmpty()&&!failed)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  if(shown.isEmpty()&&chapters.isNotEmpty())item{Text(stringResource(R.string.science_no_match))}
  items(shown,key={it.id}){c->Card(onClick={selected=c.id},modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Text(c.title,style=MaterialTheme.typography.titleMedium);Text(c.summary,style=MaterialTheme.typography.bodyMedium);Text(stringResource(R.string.science_read_arrow),color=MaterialTheme.colorScheme.primary)}}}
  item{FileExport(stringResource(R.string.science_download_guide),"MarsEvents-science-guide.md","text/markdown",chapters.isNotEmpty()){("# "+guideHeading+"\n\n"+guideReviewed+"\n\n"+chapters.joinToString("\n\n"){it.markdown()}).toByteArray()}}
  item{FileExport(stringResource(R.string.science_download_json),"MarsEvents-science.json","application/json",chapters.isNotEmpty()){scienceAsset(context,"mars-science.json").toByteArray()}}
 }
 chapters.find{it.id==selected}?.let{c->ScienceDialog(stringResource(R.string.science_chapter_title),{selected=null}){ChapterReader(c)}}
}
@Composable private fun ChapterReader(c:ScienceChapter){val links=LocalUriHandler.current
 LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Text(c.title,style=MaterialTheme.typography.headlineMedium);Text(c.summary,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)}
  items(c.body.split("\n\n")){SelectionContainer{Text(it,style=MaterialTheme.typography.bodyLarge)}}
  item{Text(stringResource(R.string.science_sources),style=MaterialTheme.typography.titleLarge)}
  items(c.sources){u->TextButton(onClick={links.openUri(u)}){Text(u)}}
  item{FileExport(stringResource(R.string.science_download_chapter),"MarsEvents-${c.id}.md","text/markdown"){c.markdown().toByteArray()}}
 }
}
internal data class SeasonNote(val north:String,val south:String,val range:String,val sols:Int,val expect:String,val observe:String)
internal val marsSeasonNotes=listOf(
 SeasonNote("Spring","Autumn","0° ≤ Ls < 90°",194,"The north polar seasonal cap retreats as sunlight returns. The south moves toward colder, darker conditions. The aphelion cloud belt develops across low latitudes during the first half of the Mars year.","Follow the north cap edge, morning/evening limb haze and bright orographic clouds near volcanoes. Viewing geometry may hide the pole; do not infer cap change from a single image."),
 SeasonNote("Summer","Winter","90° ≤ Ls < 180°",178,"The north polar cap approaches its seasonal minimum. Southern polar night supports frost accumulation and a polar hood. Water-ice clouds can remain conspicuous during the cooler aphelion part of the orbit.","Compare repeat images at similar central meridians. Look for low-latitude clouds and polar haze, allowing for the changing tilt toward Earth. A bright hood can conceal the underlying cap."),
 SeasonNote("Autumn","Spring","180° ≤ Ls < 270°",142,"The south polar seasonal cap recedes. Mars approaches perihelion near Ls 251°, receiving more sunlight. Regional dust activity is generally more vigorous; some years produce planet-encircling storms.","Monitor yellowish dust clouds, changing albedo contrast and the south cap. Treat storm growth as something to observe, not a calendar prediction. Keep exposure and processing comparable."),
 SeasonNote("Winter","Summer","270° ≤ Ls < 360°",154,"The north experiences polar winter and seasonal frost accumulation; the southern cap is near its minimum. The dusty perihelion season can continue into this quadrant before activity wanes toward the next equinox.","Watch the northern polar hood, southern high-latitude detail and lingering dust. A larger apparent Mars disk does not guarantee visibility through dust or poor terrestrial seeing.")
)
@Composable internal fun SeasonGuide(){val now=marsNow();val c=MarsCalendar.at(now);val active=MarsCalendar.seasonIndex(c.solarLongitude);val links=LocalUriHandler.current
 LazyColumn(Modifier.testTag("season-guide"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Text("One planet · opposite seasons",style=MaterialTheme.typography.headlineMedium);Text("Now: Ls ${number(c.solarLongitude,2)}° · north ${marsSeasonNotes[active].north.lowercase()} / south ${marsSeasonNotes[active].south.lowercase()}",color=MaterialTheme.colorScheme.primary)}
  item{Text("These are seasonal tendencies, not daily forecasts. Mars' eccentric orbit makes the seasons unequal. Durations below are rounded mean sols; local weather, altitude and illumination vary.")}
  items(marsSeasonNotes){s->val current=s==marsSeasonNotes[active];Card(colors=CardDefaults.cardColors(containerColor=if(current)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text((if(current)"NOW · " else "")+"North ${s.north} / South ${s.south}",style=MaterialTheme.typography.titleLarge);Text("${s.range} · about ${s.sols} sols",style=MaterialTheme.typography.labelLarge);Text(s.expect);Text("What to look for",style=MaterialTheme.typography.titleMedium);Text(s.observe)
  }}}
  item{Text("Ls is an orbital angle, not a date on Earth's calendar. Northern spring begins at Ls 0°; seasons do not remain in the same Earth months from one year to the next.",style=MaterialTheme.typography.bodySmall)}
  item{TextButton(onClick={links.openUri("https://doi.org/10.1007/s11214-024-01092-z")}){Text("Scientific review · Dust and Clouds on Mars")}}
  item{FileExport("Download all seasons · text","MarsEvents-seasons.txt","text/plain"){marsSeasonNotes.joinToString("\n\n"){"North ${it.north} / South ${it.south}\n${it.range}; approximately ${it.sols} sols\n${it.expect}\nObserving: ${it.observe}"}.toByteArray()}}
 }
}
@Composable internal fun AboutMarsEvents(red:Boolean=false){val links=LocalUriHandler.current
 LazyColumn(contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
  item{Image(painterResource(R.drawable.mars_brand),"MarsEvents Mars icon",Modifier.size(140.dp),colorFilter=if(red)androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.Red,androidx.compose.ui.graphics.BlendMode.Modulate)else null);Text("MarsEvents",style=MaterialTheme.typography.headlineLarge);Text("IBSoft",style=MaterialTheme.typography.titleLarge);Text("Ioannis A. Bouhras",style=MaterialTheme.typography.titleMedium)}
  item{TextButton(onClick={links.openUri("mailto:ioannis.bouhras@gmail.com")}){Text("ioannis.bouhras@gmail.com")}}
  item{Card{Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
   Text("If you find my software useful, consider buying me a coffee! Your support helps me maintain and improve my open-source projects.")
   MoreAction("Buy me a coffee · €4",R.drawable.ic_coffee,onClick={links.openUri("https://www.paypal.com/paypalme/insbhrs/4EUR")})
   Text("Opens PayPal in your browser. Payment is optional and completed there.",style=MaterialTheme.typography.bodySmall)
  }}}
  item{Text("An independent Mars observing companion. Not affiliated with NASA, ESA, JPL, or Planetary Events. Scientific datasets, map assets and libraries retain their own attribution and licences.",style=MaterialTheme.typography.bodyMedium)}
  item{SourceNotices()}
 }
}

@Composable internal fun AboutEntry(red:Boolean){var open by rememberSaveable{mutableStateOf(false)};MoreAction("About MarsEvents · IBSoft",R.drawable.ic_info,onClick={open=true},highlight=true,red=red);if(open)ScienceDialog("About MarsEvents",{open=false}){AboutMarsEvents(red)}}
