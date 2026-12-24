package org.marsevents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.io.File
import java.time.*
import java.util.UUID

@Composable internal fun JournalEntry(site:Site?,g:MarsGeometry?) {
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction("Observation journal & reports",R.drawable.ic_journal,onClick={open=true})
 if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){JournalView(site,g){open=false}}}
}
@Composable private fun JournalView(site:Site?,g:MarsGeometry?,onClose:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope();val store=remember{JournalStore(context)}
 var rows by remember{mutableStateOf<List<JournalSession>>(emptyList())};var loading by remember{mutableStateOf(true)};var busy by remember{mutableStateOf(false)};var failed by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf("")};var search by rememberSaveable{mutableStateOf("")};var starred by rememberSaveable{mutableStateOf(false)}
 var editing by remember{mutableStateOf<JournalSession?>(null)};var adding by rememberSaveable{mutableStateOf(false)};var remove by remember{mutableStateOf<JournalSession?>(null)};var incoming by remember{mutableStateOf<JournalBackup.Bundle?>(null)}
 var location by rememberSaveable{mutableStateOf(false)};var photos by rememberSaveable{mutableStateOf(false)}
 LaunchedEffect(Unit){try{rows=withContext(Dispatchers.IO){store.load()}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true;status="The journal could not be read. Its existing files are preserved."}finally{loading=false}}
 fun save(list:List<JournalSession>){scope.launch{busy=true;try{withContext(Dispatchers.IO){store.save(list)};rows=list;editing=null;adding=false;status="Saved privately on this device"}catch(e:CancellationException){throw e}catch(_:Exception){status="Could not save. Existing journal data is retained."}finally{busy=false}}}
 val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{busy=true;try{incoming=withContext(Dispatchers.IO){store.readBackup(uri)}}catch(e:CancellationException){throw e}catch(_:Exception){status="Invalid or oversized journal backup."}finally{busy=false}}}
 val filtered=rows.filter{(!starred||it.rating>=4)&&(search.isBlank()||listOf(it.title,it.notes,it.tags,it.siteName,it.equipment).any{s->s.contains(search,true)})}.sortedByDescending{it.instant}
 LazyColumn(Modifier.systemBarsPadding().testTag("journal-list"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Mars journal",style=MaterialTheme.typography.headlineMedium);TextButton(onClick=onClose){Text("Close")}}}
  item{Text("Private sessions, equipment and conditions snapshots, notes and photos. Photos are re-encoded to remove embedded metadata; keep originals elsewhere if needed.",style=MaterialTheme.typography.bodySmall)}
  if(loading||busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  if(status.isNotEmpty())item{Text(status)}
  item{MoreAction("New observation",R.drawable.ic_journal,enabled=!busy&&!loading&&!failed&&rows.size<1000,onClick={adding=true})}
  item{OutlinedTextField(search,{search=it},label={Text("Search notes, tags, sites or equipment")},modifier=Modifier.fillMaxWidth())}
  item{FilterChip(starred,{starred=!starred},label={Text("Favourites · rating 4–5")})}
  if(filtered.isEmpty()&&!loading)item{Text("No matching observations")}
  filtered.forEach{s->item(key=s.id){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(s.title,style=MaterialTheme.typography.titleLarge);Text("${s.instant.atZone(ZoneId.of(s.zone))} · ${s.rating}/5",style=MaterialTheme.typography.bodySmall)
   Text(s.tags);Text(s.notes.take(300));Text("${s.photos.size} photo(s) · ${s.siteName}",style=MaterialTheme.typography.bodySmall)
   Row{TextButton(enabled=!busy,onClick={editing=s}){Text("Open / edit")};TextButton(enabled=!busy,onClick={remove=s}){Text("Delete")}}
   FileExport("Download this report · PDF","MarsEvents-observation-${s.id}.pdf","application/pdf",uniform=false){journalReport(listOf(s),store,location,photos)}
  }}}}
  item{HorizontalDivider()}
  item{Text("Export privacy",style=MaterialTheme.typography.titleLarge)}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Include site name and coordinates",Modifier.weight(1f));Switch(location,{location=it})}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Include selected-session photos",Modifier.weight(1f));Switch(photos,{photos=it})}}
  item{Text("Exports use the ${filtered.size} matching sessions. Site fields and photos are excluded by default. Review free-text notes and visible photo content for personal information.",style=MaterialTheme.typography.bodySmall)}
  item{FileExport("Download journal · CSV","MarsEvents-journal.csv","text/csv",filtered.isNotEmpty()){JournalBackup.csv(filtered,location).toByteArray()}}
  item{FileExport("Download reports · PDF","MarsEvents-journal.pdf","application/pdf",filtered.isNotEmpty()){journalReport(filtered,store,location,photos)}}
  item{FileExport("Portable journal backup · JSON","MarsEvents-journal-v1.json","application/json",filtered.isNotEmpty()){store.backup(filtered,location,photos)}}
  item{MoreAction("Import journal backup",R.drawable.ic_download,enabled=!busy&&!loading&&!failed,onClick={importer.launch(arrayOf("application/json","text/plain"))})}
 }
 if(adding||editing!=null)JournalEditor(editing,site,g,store,busy,{adding=false;editing=null}){s->save(rows.filterNot{it.id==s.id}+s)}
 remove?.let{s->AlertDialog(onDismissRequest={remove=null},title={Text("Delete observation?")},text={Text("${s.title} and its private photo copies will be removed. Other sessions are kept.")},confirmButton={TextButton(onClick={save(rows.filterNot{it.id==s.id});remove=null}){Text("Delete")}},dismissButton={TextButton(onClick={remove=null}){Text("Cancel")}})}
 incoming?.let{bundle->AlertDialog(onDismissRequest={incoming=null},title={Text("Import ${bundle.sessions.size} observations? ")},text={Text("${bundle.images.size} photo files. Existing sessions are kept; conflicting IDs become copies. Imported photos are validated and stripped of metadata again.")},confirmButton={TextButton(enabled=!busy&&rows.size+bundle.sessions.size<=1000,onClick={scope.launch{busy=true;try{val merged=withContext(Dispatchers.IO){store.import(rows,bundle)};rows=merged;incoming=null;status="Journal imported"}catch(e:CancellationException){throw e}catch(_:Exception){status="Import failed. Existing journal is unchanged.";incoming=null}finally{busy=false}}}){Text("Import copies")}},dismissButton={TextButton(onClick={incoming=null}){Text("Cancel")}})}
}
@Composable private fun JournalEditor(original:JournalSession?,site:Site?,g:MarsGeometry?,store:JournalStore,busy:Boolean,onCancel:()->Unit,onSave:(JournalSession)->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope()
 var title by rememberSaveable{mutableStateOf(original?.title ?: "Mars observation")};var time by rememberSaveable{mutableStateOf((original?.instant ?: g?.instant ?: Instant.now()).toString())}
 var notes by rememberSaveable{mutableStateOf(original?.notes.orEmpty())};var equipment by rememberSaveable{mutableStateOf(original?.equipment.orEmpty())};var conditions by rememberSaveable{mutableStateOf(original?.conditions.orEmpty())};var tags by rememberSaveable{mutableStateOf(original?.tags.orEmpty())};var rating by rememberSaveable{mutableIntStateOf(original?.rating ?: 0)}
 var photoIds by rememberSaveable{mutableStateOf(original?.photos ?: emptyList())};val added=remember{mutableListOf<String>()};var committed by remember{mutableStateOf(false)};var photoBusy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")}
 var rigs by remember{mutableStateOf<List<Equipment>>(emptyList())};var rigMenu by remember{mutableStateOf(false)}
 LaunchedEffect(Unit){rigs=withContext(Dispatchers.IO){runCatching{EquipmentBackup.decode(File(context.filesDir,"equipment-v1.json").readText())}.getOrDefault(emptyList())}}
 DisposableEffect(Unit){onDispose{if(!committed)added.forEach{store.photo(it).delete()}}}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->scope.launch{photoBusy=true;try{require(photoIds.size+uris.size<=12);for(uri in uris){val id=withContext(Dispatchers.IO){store.addPhoto(uri)};added+=id;photoIds=photoIds+id}}catch(e:CancellationException){throw e}catch(_:Exception){error="Photo could not be imported (12 photos max; 20 MB per input). Supported images are resized and saved as JPEG."}finally{photoBusy=false}}}
 val snapshot=remember{original?.science ?: g?.let{"${it.instant} · Mars diameter ${it.diameterArcsec} arcsec; CM ${it.centralMeridianWest}° W; Ls ${it.solarLongitude}°. ${it.source}"}.orEmpty()}
 Dialog(onDismissRequest={if(!busy&&!photoBusy)onCancel()},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){
  LazyColumn(Modifier.systemBarsPadding().imePadding().testTag("journal-editor"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Text("Observation session",style=MaterialTheme.typography.headlineMedium)}
   item{OutlinedTextField(title,{title=it.take(200)},label={Text("Session title")},modifier=Modifier.fillMaxWidth())}
   item{OutlinedTextField(time,{time=it},label={Text("Observation time · UTC ISO 8601")},modifier=Modifier.fillMaxWidth())}
   item{Text("Site: ${original?.siteName ?: site?.name ?: "Not recorded"} · ${original?.zone ?: site?.zoneId ?: "UTC"}")}
   item{OutlinedTextField(tags,{tags=it.take(500)},label={Text("Tags / event name")},modifier=Modifier.fillMaxWidth())}
   item{Text("Rating: $rating / 5");Slider(rating.toFloat(),{rating=it.toInt()},valueRange=0f..5f,steps=4)}
   item{OutlinedTextField(equipment,{equipment=it.take(10000)},label={Text("Equipment, filter, exposure, gain, ROI, frame rate")},modifier=Modifier.fillMaxWidth(),minLines=3)}
   if(rigs.isNotEmpty())item{Box{TextButton(onClick={rigMenu=true}){Text("Snapshot saved equipment")};DropdownMenu(rigMenu,{rigMenu=false}){rigs.forEach{r->DropdownMenuItem(text={Text(r.name)},onClick={equipment="${r.name}: ${r.telescopeType}; aperture ${r.apertureMm} mm; effective focal ${r.effectiveFocalMm} mm; f/${r.focalRatio}; pixel ${r.pixelMicrons} µm; bin ${r.binning}; ${r.mount}";rigMenu=false})}}}}
   item{OutlinedTextField(conditions,{conditions=it.take(10000)},label={Text("Conditions / weather snapshot")},modifier=Modifier.fillMaxWidth(),minLines=3)}
   item{TextButton(onClick={scope.launch{try{conditions=withContext(Dispatchers.IO){val lat=if(original!=null)original.latitude else site?.latitude;val lon=if(original!=null)original.longitude else site?.longitude;require(lat!=null&&lon!=null);val f=File(context.filesDir,"weather/${WeatherContract.coordinate(lat)}_${WeatherContract.coordinate(lon)}_best_match.json");val cached=org.json.JSONObject(f.readText());val forecast=WeatherContract.decode(cached.getString("forecast"),Instant.parse(cached.getString("fetched")));val hour=forecast.hourAt(Instant.parse(time)) ?: error("Outside forecast");"Open-Meteo cached forecast, retrieved ${forecast.fetched}; valid ${hour.instant}: "+hour.values.entries.filter{it.value!=null}.joinToString{"${it.key}: ${it.value} ${WeatherContract.units[it.key]}"}}}catch(e:CancellationException){throw e}catch(_:Exception){error="No matching cached forecast. You can enter observed conditions manually."}}}){Text("Snapshot cached weather")}}
   item{OutlinedTextField(notes,{notes=it.take(20000)},label={Text("Observation notes")},modifier=Modifier.fillMaxWidth(),minLines=5)}
   item{Text(snapshot.ifBlank{"No scientific snapshot available"},style=MaterialTheme.typography.bodySmall)}
   item{Text("Session checklist: telescope cooled · collimation/focus checked · clock synced · capture settings recorded · files backed up",style=MaterialTheme.typography.bodySmall)}
   item{MoreAction("Add photos · remove embedded metadata",R.drawable.ic_plus,enabled=!busy&&!photoBusy&&photoIds.size<12,onClick={picker.launch(arrayOf("image/*"))})}
   if(photoBusy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
   photoIds.forEach{id->item(key=id){JournalPhoto(store.photo(id));TextButton(enabled=!photoBusy&&!busy,onClick={photoIds=photoIds-id}){Text("Remove photo")}}}
   if(error.isNotEmpty())item{Text(error,color=MaterialTheme.colorScheme.error)}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=!busy&&!photoBusy,onClick={try{val session=JournalSession(original?.id ?: UUID.randomUUID().toString(),title.trim(),Instant.parse(time.trim()),original?.zone ?: site?.zoneId ?: "UTC",original?.siteName ?: site?.name ?: "Not recorded",if(original!=null)original.latitude else site?.latitude,if(original!=null)original.longitude else site?.longitude,notes,equipment,conditions,tags,rating,photoIds,snapshot);committed=true;onSave(session)}catch(_:Exception){error="Enter a title and valid UTC time, for example 2026-12-24T20:00:00Z."}}){Text("Save observation")};TextButton(enabled=!busy&&!photoBusy,onClick=onCancel){Text("Cancel")}}}
  }
 }}
}
@Composable private fun JournalPhoto(file:File) {
 val bitmap by produceState<Bitmap?>(null,file){value=withContext(Dispatchers.IO){BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply{inSampleSize=2})}}
 bitmap?.let{Image(it.asImageBitmap(),"Private observation photo",Modifier.fillMaxWidth().heightIn(max=300.dp))}
}
