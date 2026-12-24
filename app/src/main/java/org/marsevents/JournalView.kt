package org.marsevents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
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
 MoreAction(AppText.get(R.string.ui_172),R.drawable.ic_journal,onClick={open=true})
 if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){JournalView(site,g){open=false}}}
}
@Composable private fun JournalView(site:Site?,g:MarsGeometry?,onClose:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope();val store=remember{JournalStore(context)}
 var rows by remember{mutableStateOf<List<JournalSession>>(emptyList())};var loading by remember{mutableStateOf(true)};var busy by remember{mutableStateOf(false)};var failed by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf("")};var search by rememberSaveable{mutableStateOf("")};var starred by rememberSaveable{mutableStateOf(false)}
 var editing by remember{mutableStateOf<JournalSession?>(null)};var adding by rememberSaveable{mutableStateOf(false)};var remove by remember{mutableStateOf<JournalSession?>(null)};var incoming by remember{mutableStateOf<JournalBackup.Bundle?>(null)}
 var location by rememberSaveable{mutableStateOf(false)};var photos by rememberSaveable{mutableStateOf(false)}
 LaunchedEffect(Unit){try{rows=withContext(Dispatchers.IO){store.load()}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true;status=AppText.get(R.string.ui_173)}finally{loading=false}}
 fun save(list:List<JournalSession>){scope.launch{busy=true;try{withContext(Dispatchers.IO){store.save(list)};rows=list;editing=null;adding=false;status=AppText.get(R.string.ui_174)}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_175)}finally{busy=false}}}
 val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{busy=true;try{incoming=withContext(Dispatchers.IO){store.readBackup(uri)}}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_176)}finally{busy=false}}}
 val filtered=rows.filter{(!starred||it.rating>=4)&&(search.isBlank()||listOf(it.title,it.notes,it.tags,it.siteName,it.equipment).any{s->s.contains(search,true)})}.sortedByDescending{it.instant}
 LazyColumn(Modifier.systemBarsPadding().testTag("journal-list"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(AppText.get(R.string.ui_178),style=MaterialTheme.typography.headlineMedium);TextButton(onClick=onClose){Text(AppText.get(R.string.ui_38))}}}
  item{Text(AppText.get(R.string.ui_179),style=MaterialTheme.typography.bodySmall)}
  if(loading||busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  if(status.isNotEmpty())item{Text(status)}
  item{MoreAction(AppText.get(R.string.ui_180),R.drawable.ic_journal,enabled=!busy&&!loading&&!failed&&rows.size<1000,onClick={adding=true})}
  item{ValidatedTextField(search,{search=it},label={Text(AppText.get(R.string.ui_181))},modifier=Modifier.fillMaxWidth())}
  item{FilterChip(starred,{starred=!starred},label={Text(AppText.get(R.string.ui_182))})}
  if(filtered.isEmpty()&&!loading)item{Text(AppText.get(R.string.ui_183))}
  filtered.forEach{s->item(key=s.id){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(s.title,style=MaterialTheme.typography.titleLarge);Text("${s.instant.atZone(ZoneId.of(s.zone))} · ${s.rating}/5",style=MaterialTheme.typography.bodySmall)
   Text(s.tags);Text(s.notes.take(300));Text(AppText.get(R.string.ui_184, s.photos.size, s.siteName),style=MaterialTheme.typography.bodySmall)
   Row{TextButton(enabled=!busy,onClick={editing=s}){Text(AppText.get(R.string.ui_185))};TextButton(enabled=!busy,onClick={remove=s}){Text(AppText.get(R.string.ui_47))}}
   FileExport(AppText.get(R.string.ui_186),"MarsEvents-observation-${s.id}.pdf","application/pdf",uniform=false){journalReport(listOf(s),store,location,photos)}
  }}}}
  item{HorizontalDivider()}
  item{Text(AppText.get(R.string.ui_188),style=MaterialTheme.typography.titleLarge)}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(AppText.get(R.string.ui_189),Modifier.weight(1f));Switch(location,{location=it})}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(AppText.get(R.string.ui_190),Modifier.weight(1f));Switch(photos,{photos=it})}}
  item{Text(AppText.get(R.string.ui_191, filtered.size),style=MaterialTheme.typography.bodySmall)}
  item{FileExport(AppText.get(R.string.ui_192),"MarsEvents-journal.csv","text/csv",filtered.isNotEmpty()){JournalBackup.csv(filtered,location).toByteArray()}}
  item{FileExport(AppText.get(R.string.ui_193),"MarsEvents-journal.pdf","application/pdf",filtered.isNotEmpty()){journalReport(filtered,store,location,photos)}}
  item{FileExport(AppText.get(R.string.ui_194),"MarsEvents-journal-v1.json","application/json",filtered.isNotEmpty()){store.backup(filtered,location,photos)}}
  item{MoreAction(AppText.get(R.string.ui_195),R.drawable.ic_download,enabled=!busy&&!loading&&!failed,onClick={importer.launch(arrayOf("application/json","text/plain"))})}
 }
 if(adding||editing!=null)JournalEditor(editing,site,g,store,busy,{adding=false;editing=null}){s->save(rows.filterNot{it.id==s.id}+s)}
 remove?.let{s->AlertDialog(onDismissRequest={remove=null},title={Text(AppText.get(R.string.ui_196))},text={Text(AppText.get(R.string.ui_197, s.title))},confirmButton={TextButton(onClick={save(rows.filterNot{it.id==s.id});remove=null}){Text(AppText.get(R.string.ui_47))}},dismissButton={TextButton(onClick={remove=null}){Text(AppText.get(R.string.ui_54))}})}
 incoming?.let{bundle->AlertDialog(onDismissRequest={incoming=null},title={Text(AppText.get(R.string.ui_198, bundle.sessions.size))},text={Text(AppText.get(R.string.ui_199, bundle.images.size))},confirmButton={TextButton(enabled=!busy&&rows.size+bundle.sessions.size<=1000,onClick={scope.launch{busy=true;try{val merged=withContext(Dispatchers.IO){store.import(rows,bundle)};rows=merged;incoming=null;status=AppText.get(R.string.ui_200)}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_201);incoming=null}finally{busy=false}}}){Text(AppText.get(R.string.ui_57))}},dismissButton={TextButton(onClick={incoming=null}){Text(AppText.get(R.string.ui_54))}})}
}
@Composable private fun JournalEditor(original:JournalSession?,site:Site?,g:MarsGeometry?,store:JournalStore,busy:Boolean,onCancel:()->Unit,onSave:(JournalSession)->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope()
 var title by rememberSaveable{mutableStateOf(original?.title ?: AppText.get(R.string.ui_202))};var time by rememberSaveable{mutableStateOf((original?.instant ?: g?.instant ?: Instant.now()).toString())}
 var notes by rememberSaveable{mutableStateOf(original?.notes.orEmpty())};var equipment by rememberSaveable{mutableStateOf(original?.equipment.orEmpty())};var conditions by rememberSaveable{mutableStateOf(original?.conditions.orEmpty())};var tags by rememberSaveable{mutableStateOf(original?.tags.orEmpty())};var rating by rememberSaveable{mutableIntStateOf(original?.rating ?: 0)}
 var photoIds by rememberSaveable{mutableStateOf(original?.photos ?: emptyList())};val added=remember{mutableListOf<String>()};var committed by remember{mutableStateOf(false)};var photoBusy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")}
 var rigs by remember{mutableStateOf<List<Equipment>>(emptyList())};var rigMenu by remember{mutableStateOf(false)}
 var submitted by rememberSaveable{mutableStateOf(false)}
 val titleIssue=FormInput.text(title.trim(),200,true);val timeIssue=FormInput.instant(time,Instant.parse("1900-01-01T00:00:00Z"),Instant.parse("2201-01-01T00:00:00Z"))
 val journalScroll=rememberLazyListState()
 LaunchedEffect(Unit){rigs=withContext(Dispatchers.IO){runCatching{EquipmentBackup.decode(File(context.filesDir,"equipment-v1.json").readText())}.getOrDefault(emptyList())}}
 DisposableEffect(Unit){onDispose{if(!committed)added.forEach{store.photo(it).delete()}}}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->scope.launch{photoBusy=true;try{require(photoIds.size+uris.size<=12);for(uri in uris){val id=withContext(Dispatchers.IO){store.addPhoto(uri)};added+=id;photoIds=photoIds+id}}catch(e:CancellationException){throw e}catch(_:Exception){error=AppText.get(R.string.ui_203)}finally{photoBusy=false}}}
 val snapshot=remember{original?.science ?: g?.let{AppText.get(R.string.ui_204, it.instant, it.diameterArcsec, it.centralMeridianWest, it.solarLongitude, it.source)}.orEmpty()}
 Dialog(onDismissRequest={if(!busy&&!photoBusy)onCancel()},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){
  LazyColumn(Modifier.systemBarsPadding().imePadding().testTag("journal-editor"),state=journalScroll,contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Text(AppText.get(R.string.ui_206),style=MaterialTheme.typography.headlineMedium)}
   item{ValidatedTextField(title,{title=it},showErrors=submitted,validation={titleIssue},label={Text(AppText.get(R.string.ui_207))},modifier=Modifier.fillMaxWidth())}
   item{ValidatedTextField(time,{time=it},showErrors=submitted,validation={timeIssue},label={Text(AppText.get(R.string.ui_208))},modifier=Modifier.fillMaxWidth())}
   item{Text(AppText.get(R.string.ui_209, original?.siteName ?: site?.name ?: AppText.get(R.string.ui_22), original?.zone ?: site?.zoneId ?: "UTC"))}
   item{ValidatedTextField(tags,{tags=it},showErrors=submitted,maxLength=500,label={Text(AppText.get(R.string.ui_210))},modifier=Modifier.fillMaxWidth())}
   item{Text(AppText.get(R.string.ui_211, rating));Slider(rating.toFloat(),{rating=it.toInt()},valueRange=0f..5f,steps=4)}
   item{ValidatedTextField(equipment,{equipment=it},showErrors=submitted,maxLength=10000,label={Text(AppText.get(R.string.ui_212))},modifier=Modifier.fillMaxWidth(),minLines=3)}
   if(rigs.isNotEmpty())item{Box{TextButton(onClick={rigMenu=true}){Text(AppText.get(R.string.ui_213))};DropdownMenu(rigMenu,{rigMenu=false}){rigs.forEach{r->DropdownMenuItem(text={Text(r.name)},onClick={equipment=AppText.get(R.string.ui_214, r.name, r.telescopeType, r.apertureMm, r.effectiveFocalMm, r.focalRatio, r.pixelMicrons, r.binning, r.mount);rigMenu=false})}}}}
   item{ValidatedTextField(conditions,{conditions=it},showErrors=submitted,maxLength=10000,label={Text(AppText.get(R.string.ui_215))},modifier=Modifier.fillMaxWidth(),minLines=3)}
   item{TextButton(onClick={scope.launch{try{conditions=withContext(Dispatchers.IO){val lat=if(original!=null)original.latitude else site?.latitude;val lon=if(original!=null)original.longitude else site?.longitude;require(lat!=null&&lon!=null);val f=File(context.filesDir,"weather/${WeatherContract.coordinate(lat)}_${WeatherContract.coordinate(lon)}_best_match.json");val cached=org.json.JSONObject(f.readText());val forecast=WeatherContract.decode(cached.getString("forecast"),Instant.parse(cached.getString("fetched")));val hour=forecast.hourAt(Instant.parse(time)) ?: error(AppText.get(R.string.ui_219));AppText.get(R.string.ui_220, forecast.fetched, hour.instant)+hour.values.entries.filter{it.value!=null}.joinToString{"${it.key}: ${it.value} ${WeatherContract.units[it.key]}"}}}catch(e:CancellationException){throw e}catch(_:Exception){error=AppText.get(R.string.ui_221)}}}){Text(AppText.get(R.string.ui_222))}}
   item{ValidatedTextField(notes,{notes=it},showErrors=submitted,maxLength=20000,label={Text(AppText.get(R.string.ui_223))},modifier=Modifier.fillMaxWidth(),minLines=5)}
   item{Text(snapshot.ifBlank{AppText.get(R.string.ui_224)},style=MaterialTheme.typography.bodySmall)}
   item{Text(AppText.get(R.string.ui_225),style=MaterialTheme.typography.bodySmall)}
   item{MoreAction(AppText.get(R.string.ui_226),R.drawable.ic_plus,enabled=!busy&&!photoBusy&&photoIds.size<12,onClick={picker.launch(arrayOf("image/*"))})}
   if(photoBusy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
   photoIds.forEach{id->item(key=id){JournalPhoto(store.photo(id));TextButton(enabled=!photoBusy&&!busy,onClick={photoIds=photoIds-id}){Text(AppText.get(R.string.ui_227))}}}
   if(error.isNotEmpty())item{Text(error,color=MaterialTheme.colorScheme.error)}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=!busy&&!photoBusy,onClick={submitted=true
    val invalidIndex=when{titleIssue!=null->1;timeIssue!=null->2;FormInput.text(tags,500)!=null->4;FormInput.text(equipment,10000)!=null->6;FormInput.text(conditions,10000)!=null->if(rigs.isEmpty())7 else 8;FormInput.text(notes,20000)!=null->if(rigs.isEmpty())9 else 10;else->null}
    if(invalidIndex!=null){scope.launch{journalScroll.animateScrollToItem(invalidIndex)}}else try{val session=JournalSession(original?.id ?: UUID.randomUUID().toString(),title.trim(),Instant.parse(time.trim()),original?.zone ?: site?.zoneId ?: "UTC",original?.siteName ?: site?.name ?: AppText.get(R.string.ui_22),if(original!=null)original.latitude else site?.latitude,if(original!=null)original.longitude else site?.longitude,notes,equipment,conditions,tags,rating,photoIds,snapshot);committed=true;onSave(session)}catch(_:Exception){error=AppText.get(R.string.validation_summary)}}){Text(AppText.get(R.string.ui_229))};TextButton(enabled=!busy&&!photoBusy,onClick=onCancel){Text(AppText.get(R.string.ui_54))}}}
  }
 }}
}
@Composable private fun JournalPhoto(file:File) {
 val bitmap by produceState<Bitmap?>(null,file){value=withContext(Dispatchers.IO){BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply{inSampleSize=2})}}
 bitmap?.let{Image(it.asImageBitmap(),AppText.get(R.string.ui_230),Modifier.fillMaxWidth().heightIn(max=300.dp))}
}
