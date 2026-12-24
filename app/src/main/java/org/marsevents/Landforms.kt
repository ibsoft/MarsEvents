package org.marsevents

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal data class StudyRoi(val latitude:Double,val longitudeEast:Double,val source:String,val network:String,val name:String)
internal data class Landform(val chapter:ScienceChapter,val photo:AtlasPhoto,val roi:StudyRoi?)
private fun guideFile(environment:Boolean)=if(environment)"environment"else"landforms"
internal fun loadLandforms(context:Context,environment:Boolean=false):List<Landform> {
 val root=JSONObject(scienceAsset(context,"atlas/${guideFile(environment)}.json"));val rows=root.getJSONArray("regions")
 return (0 until rows.length()).map{i->val o=rows.getJSONObject(i);val s=o.getJSONArray("sources")
  val c=ScienceChapter(o.getString("id"),o.getString("title"),o.getString("summary"),o.getString("body"),(0 until s.length()).map{s.getString(it)},root.getString("language"))
  Landform(c,AtlasPhoto(c.id,c.title,o.getString("caption"),o.getString("credit"),AppText.inContext(context,R.string.landforms_released,o.getString("date")),o.getString("file"),o.getString("source"),o.getString("download"),"landforms"),o.optJSONObject("roi")?.let{q->StudyRoi(q.getDouble("latitude"),q.getDouble("longitudeEast"),q.getString("source"),q.getString("network"),q.getString("name"))})
 }
}
internal fun landformsZip(context:Context,environment:Boolean=false):ByteArray = ByteArrayOutputStream().use{out->
 ZipOutputStream(out).use{zip->
  fun add(name:String,data:ByteArray){zip.putNextEntry(ZipEntry(name));zip.write(data);zip.closeEntry()}
  add("${guideFile(environment)}.json",scienceAsset(context,"atlas/${guideFile(environment)}.json").toByteArray())
  add("MAP-NOTICE.txt",context.assets.open("MARS-MAP-NOTICE.txt").use{it.readBytes()})
  add("NOTICE.txt",context.assets.open("atlas/LANDFORMS-NOTICE.txt").use{it.readBytes()})
  loadLandforms(context,environment).forEach{r->add("${r.chapter.id}.md",r.chapter.markdown().toByteArray());add(r.photo.file,context.assets.open("atlas/${r.photo.file}").use{it.readBytes()})}
 };out.toByteArray()
}
@Composable internal fun LandformsEntry(red:Boolean,environment:Boolean=false){
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction(stringResource(if(environment)R.string.science_environment else R.string.landforms_title),if(environment)R.drawable.ic_orbit else R.drawable.ic_mountains,onClick={open=true})
 if(open)ScienceDialog(stringResource(if(environment)R.string.science_environment else R.string.landforms_title),{open=false}){LandformsScreen(red,environment)}
}
@Composable internal fun LandformsScreen(red:Boolean,environment:Boolean=false){
 val context=LocalContext.current;val links=LocalUriHandler.current
 var rows by remember(environment){mutableStateOf<List<Landform>?>(null)};var failed by remember(environment){mutableStateOf(false)}
 var mapOpen by rememberSaveable{mutableStateOf(false)};var selected by rememberSaveable{mutableStateOf("")}
 var query by rememberSaveable{mutableStateOf("")};var photoId by rememberSaveable{mutableStateOf<String?>(null)}
 LaunchedEffect(context,environment){try{rows=withContext(Dispatchers.IO){loadLandforms(context,environment)}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
 LazyColumn(Modifier.fillMaxSize().testTag("landforms-list"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Text(stringResource(if(environment)R.string.science_environment else R.string.landforms_title),style=MaterialTheme.typography.headlineSmall)}
  item{Text(stringResource(if(environment)R.string.environment_intro else R.string.landforms_intro),style=MaterialTheme.typography.bodyMedium)}
  item{ValidatedTextField(query,{query=it},maxLength=200,label={Text(stringResource(R.string.atlas_search))},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("landforms-search"))}
  if(failed)item{Text(stringResource(R.string.atlas_failed),color=MaterialTheme.colorScheme.error)}
  if(rows==null&&!failed)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  rows?.let{data->
   item{FileExport(stringResource(R.string.landforms_download),"MarsEvents-${guideFile(environment)}.zip","application/zip"){landformsZip(context,environment)}}
   if(!environment)item{MoreAction(stringResource(R.string.landforms_map),R.drawable.ic_location,onClick={selected="";mapOpen=true})}
   val shown=data.filter{scienceMatches(it.chapter,query)}
   item{Text(stringResource(R.string.atlas_count,shown.size),style=MaterialTheme.typography.labelMedium)}
   if(shown.isEmpty())item{Text(stringResource(R.string.atlas_no_match))}
   items(shown,key={it.chapter.id}){r->
    var expanded by rememberSaveable(r.chapter.id){mutableStateOf(false)}
    Card(Modifier.fillMaxWidth().testTag("landform-${r.chapter.id}"),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow)){
     Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
      Text(r.chapter.title,style=MaterialTheme.typography.titleLarge)
      AtlasImage(r.photo.file,r.photo.caption,red)
      Text(r.chapter.summary,color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleMedium)
      r.roi?.let{q->Text(stringResource(R.string.landforms_coordinates,number(q.latitude,2),number(q.longitudeEast,2),q.network),style=MaterialTheme.typography.labelMedium);TextButton(onClick={selected=r.chapter.id;mapOpen=true}){Text(stringResource(R.string.landforms_map))}}
      Text(r.photo.credit,style=MaterialTheme.typography.labelSmall)
      TextButton(onClick={photoId=r.chapter.id}){Text(AppText.get(R.string.ui_597))}
      TextButton(onClick={expanded=!expanded}){Text(stringResource(if(expanded)R.string.science_collapse else R.string.science_read))}
      if(expanded){
       r.chapter.body.split("\n\n").forEach{Text(it)}
       Text(r.photo.caption,style=MaterialTheme.typography.bodySmall);Text(r.photo.date,style=MaterialTheme.typography.labelSmall)
       r.chapter.sources.forEachIndexed{i,url->TextButton(onClick={links.openUri(url)}){Text("${i+1} · ${android.net.Uri.parse(url).host} ↗")}}
       FileExport(stringResource(R.string.science_download_short),"MarsEvents-${r.chapter.id}.md","text/markdown"){r.chapter.markdown().toByteArray()}
      }
     }
    }
   }
  }
 }
 if(mapOpen)rows?.let{data->ScienceDialog(stringResource(R.string.landforms_map),{mapOpen=false}){StudyRoiMap(data,selected,red)}}
 rows?.find{it.chapter.id==photoId}?.let{r->ScienceDialog(r.chapter.title,{photoId=null}){PhotoDetail(r.photo,red)}}
}
