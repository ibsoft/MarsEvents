package org.marsevents

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AColor
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONArray
import org.marsevents.core.*
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import kotlin.math.*

internal data class AtlasPhoto(val id:String,val title:String,val caption:String,val credit:String,val date:String,val file:String,val source:String,val download:String,val group:String)
internal data class PolarRoi(val id:String,val name:String,val latitude:Double,val longitudeEast:Double,val note:String,val kind:String,val season:String,val source:String)
internal data class AtlasData(val chapters:List<ScienceChapter>,val photos:List<AtlasPhoto>,val rois:List<PolarRoi>)
internal fun loadAtlas(context:Context,polar:Boolean):AtlasData {
 fun read(n:String)=context.assets.open("atlas/$n").bufferedReader().use{it.readText()}
 val chapters=readChapters(scienceAsset(context,if(polar)"atlas/polar-science.json" else "atlas/moon-science.json"))
 val a=JSONObject(read("atlas-images.json")).getJSONArray("images")
 val photos=(0 until a.length()).map{i->val o=a.getJSONObject(i);AtlasPhoto(o.getString("id"),o.getString("title"),o.getString("caption"),o.getString("credit"),o.getString("date"),o.getString("file"),o.getString("source"),o.getString("download"),o.getString("group"))}.filter{it.group==if(polar)"polar"else"moons"}
 val r=JSONObject(read("polar-rois.json")).getJSONArray("rois")
 val rois=(0 until r.length()).map{i->val o=r.getJSONObject(i);PolarRoi(o.getString("id"),o.getString("name"),o.getDouble("latitude"),o.getDouble("longitudeEast"),o.getString("note"),o.getString("kind"),o.getString("season"),o.getString("source"))}
 return AtlasData(chapters,photos,rois)
}
internal fun atlasBitmap(context:Context,file:String):Bitmap {
 val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
 context.assets.open("atlas/$file").use{BitmapFactory.decodeStream(it,null,options)}
 require(options.outWidth>0&&options.outHeight>0)
 options.inSampleSize=1;while(max(options.outWidth,options.outHeight)/options.inSampleSize>2048)options.inSampleSize*=2
 options.inJustDecodeBounds=false
 return context.assets.open("atlas/$file").use{checkNotNull(BitmapFactory.decodeStream(it,null,options))}
}
@Composable internal fun ScienceAtlas(polar:Boolean,red:Boolean){
 val context=LocalContext.current;var data by remember(polar){mutableStateOf<AtlasData?>(null)};var failed by remember(polar){mutableStateOf(false)}
 var section by rememberSaveable(polar){mutableStateOf(if(polar)"Map & ROIs" else "Science")};var query by rememberSaveable(polar){mutableStateOf("")};var photoId by rememberSaveable{mutableStateOf<String?>(null)}
 LaunchedEffect(polar,context){try{data=withContext(Dispatchers.IO){loadAtlas(context,polar)}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
 Column(Modifier.fillMaxSize().testTag(if(polar)"polar-atlas"else"moon-atlas")){
  Column(Modifier.padding(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){Icon(painterResource(if(polar)R.drawable.nav_mars else R.drawable.ic_orbit),null,Modifier.size(28.dp));Spacer(Modifier.width(10.dp));Text(if(polar)stringResource(R.string.atlas_title)else"Phobos & Deimos",style=MaterialTheme.typography.headlineSmall)}
   Text(if(polar)stringResource(R.string.atlas_polar_subtitle)else stringResource(R.string.atlas_moon_subtitle),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
  }
  Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   (if(polar)listOf("Map & ROIs","Observe","Seasons","Science","Images","Downloads")else listOf("Science","Images","Downloads")).forEach{t->FilterChip(section==t,{section=t},label={Text(stringResource(when(t){"Map & ROIs"->R.string.atlas_map_tab;"Observe"->R.string.atlas_observe_tab;"Seasons"->R.string.science_seasons_tab;"Science"->R.string.atlas_science_tab;"Images"->R.string.atlas_images_tab;else->R.string.atlas_downloads_tab}))},leadingIcon={Icon(painterResource(when(t){"Map & ROIs"->R.drawable.ic_location;"Observe"->R.drawable.ic_telescope;"Seasons"->R.drawable.ic_sun;"Images"->R.drawable.ic_eye;"Downloads"->R.drawable.ic_download;else->R.drawable.ic_info}),null,Modifier.size(18.dp))})}
  }
  if(failed)Text(stringResource(R.string.atlas_failed),Modifier.padding(20.dp),color=MaterialTheme.colorScheme.error)
  val d=data
  if(d==null&&!failed)LinearProgressIndicator(Modifier.fillMaxWidth())
  if(d!=null)Box(Modifier.weight(1f)){
   when(section){
    "Map & ROIs"->PolarMapPanel(d,red)
    "Seasons"->PolarSeasons()
    "Images"->LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
     item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text("Historical scientific imagery",style=MaterialTheme.typography.titleLarge);Text("Tap an image to enlarge, zoom and download. Credits and acquisition or publication dates accompany every image.")}}
     items(d.photos,key={it.id}){p->Card(onClick={photoId=p.id}){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){AtlasImage(p.file,p.title,red);Text(p.title,style=MaterialTheme.typography.titleLarge);Text(p.date,style=MaterialTheme.typography.labelMedium);Text(p.caption);Text(p.credit,style=MaterialTheme.typography.bodySmall);Text("Open image ↗",color=MaterialTheme.colorScheme.primary)}}}
    }
    "Downloads"->AtlasDownloads(d,polar)
    else->{val pool=if(section=="Observe")d.chapters.filter{it.id in listOf("observe","technique")}else d.chapters
     val shown=pool.filter{scienceMatches(it,query)}
     LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
      item{OutlinedTextField(query,{query=it.take(200)},label={Text(stringResource(R.string.atlas_search))},singleLine=true,modifier=Modifier.fillMaxWidth(),trailingIcon={if(query.isNotBlank())TextButton(onClick={query=""}){Text(stringResource(R.string.science_clear))}})}
      item{Text(stringResource(R.string.atlas_count,shown.size),style=MaterialTheme.typography.labelMedium)}
      if(shown.isEmpty())item{Text(stringResource(R.string.atlas_no_match))}
      items(shown,key={it.id}){c->AtlasChapter(c)}
     }
    }
   }
  }
 }
 data?.photos?.find{it.id==photoId}?.let{p->ScienceDialog(p.title,{photoId=null}){PhotoDetail(p,red)}}
}
@Composable private fun AtlasChapter(c:ScienceChapter){val links=LocalUriHandler.current;var expanded by rememberSaveable(c.id){mutableStateOf(false)}
 Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Text(c.title,style=MaterialTheme.typography.titleLarge);Text(c.summary,color=MaterialTheme.colorScheme.primary)
  TextButton(onClick={expanded=!expanded}){Text(if(expanded)stringResource(R.string.science_collapse)else stringResource(R.string.science_read))}
  if(expanded){c.body.split("\n\n").forEach{Text(it)};Text(stringResource(R.string.science_sources),style=MaterialTheme.typography.titleMedium);c.sources.forEachIndexed{i,u->TextButton(onClick={links.openUri(u)}){Text("${i+1} · ${android.net.Uri.parse(u).host} ↗")}};FileExport(stringResource(R.string.science_download_short),"MarsEvents-${c.id}.md","text/markdown"){c.markdown().toByteArray()}}
 }}
}
@Composable private fun AtlasImage(file:String,description:String,red:Boolean){val context=LocalContext.current;val bitmap by produceState<Bitmap?>(null,file){value=withContext(Dispatchers.IO){atlasBitmap(context,file)}}
 bitmap?.let{Image(it.asImageBitmap(),description,Modifier.fillMaxWidth().heightIn(max=320.dp),colorFilter=if(red)androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.Red,androidx.compose.ui.graphics.BlendMode.Modulate)else null)} ?: LinearProgressIndicator(Modifier.fillMaxWidth())
}
@Composable private fun PhotoDetail(p:AtlasPhoto,red:Boolean){val links=LocalUriHandler.current;val context=LocalContext.current
 val bitmap by produceState<Bitmap?>(null,p.file){value=withContext(Dispatchers.IO){atlasBitmap(context,p.file)}}
 LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{bitmap?.let{ZoomImage(it,p.title,red)} ?: LinearProgressIndicator()}
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(p.caption,style=MaterialTheme.typography.bodyLarge);Text(p.date);Text(p.credit,style=MaterialTheme.typography.bodySmall)}}
  item{FileExport("Download bundled image · JPEG",p.file,"image/jpeg"){context.assets.open("atlas/${p.file}").use{it.readBytes()}}}
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){TextButton(onClick={links.openUri(p.source)}){Text("Original scientific caption ↗")};TextButton(onClick={links.openUri(p.download)}){Text("Open source image ↗")};Text("Bundled images are historical source renditions. Display zoom does not create additional resolution.",style=MaterialTheme.typography.bodySmall)}}
 }
}
@Composable private fun ZoomImage(bitmap:Bitmap,description:String,red:Boolean,onTap:((Offset)->Unit)?=null){
 var zoom by remember(bitmap){mutableFloatStateOf(1f)};var offset by remember(bitmap){mutableStateOf(Offset.Zero)}
 val transform=rememberTransformableState{factor,pan,_->zoom=(zoom*factor).coerceIn(1f,6f);offset=if(zoom==1f)Offset.Zero else offset+pan}
 Box(Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds().background(androidx.compose.ui.graphics.Color.Black).transformable(state=transform,canPan={zoom>1f})){
  Image(bitmap.asImageBitmap(),description,Modifier.fillMaxSize().graphicsLayer{scaleX=zoom;scaleY=zoom;translationX=offset.x;translationY=offset.y}.pointerInput(bitmap,zoom,offset){detectTapGestures{p->onTap?.invoke(Offset(p.x/size.width,p.y/size.height))}},contentScale=androidx.compose.ui.layout.ContentScale.Fit,colorFilter=if(red)androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.Red,androidx.compose.ui.graphics.BlendMode.Modulate)else null)
 }
 Row(verticalAlignment=Alignment.CenterVertically){Text("${number(zoom.toDouble(),1)}×",Modifier.width(45.dp));Slider(zoom,{zoom=it;if(it==1f)offset=Offset.Zero},valueRange=1f..6f,modifier=Modifier.weight(1f));TextButton(onClick={zoom=1f;offset=Offset.Zero}){Text("Reset")}}
 Text("Pinch to zoom. Drag to pan when zoomed; Reset restores page scrolling.",style=MaterialTheme.typography.bodySmall)
}
@Composable private fun PolarMapPanel(d:AtlasData,red:Boolean){
 val context=LocalContext.current;val links=LocalUriHandler.current;var north by rememberSaveable{mutableStateOf(true)};var selected by rememberSaveable{mutableStateOf("boreale")};var query by rememberSaveable{mutableStateOf("")}
 val rois=d.rois.filter{(it.latitude>0)==north};val active=rois.find{it.id==selected} ?: rois.first()
 val map by produceState<Bitmap?>(null,north,active.id){value=null;value=withContext(Dispatchers.Default){polarMap(context,north,d.rois,active.id)}}
 val cal=MarsCalendar.at(marsNow());val exportNorth=north
 LazyColumn(Modifier.testTag("polar-map-list"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){FilterChip(north,{north=true;selected="boreale"},label={Text("North pole")});FilterChip(!north,{north=false;selected="australe"},label={Text("South pole")})};Text("Now · ${MarsCalendar.hemisphereSeason(cal.solarLongitude,north)} · Ls ${number(cal.solarLongitude,1)}°",style=MaterialTheme.typography.titleMedium)}}
  item{map?.let{b->ZoomImage(b,"${if(north)"North"else"South"} polar MOLA terrain map with numbered regions; coordinates listed below",red){p->
   val nearest=rois.minByOrNull{r->val v=PolarProjection.project(r.latitude,r.longitudeEast,north);hypot(p.x-(.5+v.x*.43),p.y-(.5+v.y*.43))}
   nearest?.let{r->val v=PolarProjection.project(r.latitude,r.longitudeEast,north);if(hypot(p.x-(.5+v.x*.43),p.y-(.5+v.y*.43))<.07)selected=r.id}
  }} ?: LinearProgressIndicator(Modifier.fillMaxWidth())}
  item{Text("MOLA colour shaded relief · 60° to 90° · east-positive longitude. Colours represent terrain elevation, not current ice. Grey central disk: no source coverage above 88°. Point markers locate centres, not feature boundaries.",style=MaterialTheme.typography.bodySmall)}
  item{Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Selected ROI · ${active.name}",style=MaterialTheme.typography.titleLarge);Text(roiCoordinates(active));Text(active.kind,style=MaterialTheme.typography.labelMedium);Text(active.note);Text(active.season);TextButton(onClick={links.openUri(active.source)}){Text("Scientific ROI source ↗")}}}}
  item{OutlinedTextField(query,{query=it.take(100)},label={Text("Search polar regions")},singleLine=true,modifier=Modifier.fillMaxWidth())}
  val shown=rois.filter{foldSearch(it.name+" "+it.note).contains(foldSearch(query.trim()))}
  if(shown.isEmpty())item{Text("No matching regions in this hemisphere.")}
  items(shown,key={it.id}){r->OutlinedCard(onClick={selected=r.id},modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("${d.rois.indexOf(r)+1} · ${r.name}",style=MaterialTheme.typography.titleMedium);Text(roiCoordinates(r));Text(if(r.id==active.id)"Selected"else"Select region",color=MaterialTheme.colorScheme.primary)}}}
  item{FileExport("Download annotated map · PNG","MarsEvents-${if(north)"north"else"south"}-polar-map.png","image/png",map!=null){val b=polarMap(context,exportNorth,d.rois,active.id);try{ByteArrayOutputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray()}}finally{b.recycle()}}}
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){TextButton(onClick={links.openUri("https://mars.asu.edu/data/mola_color/")}){Text("MOLA dataset and map provenance ↗")};Text("Map: NASA/MGS/MOLA, ASU/USGS distribution. Spherical polar stereographic visualization; geographic context, not navigation. Full attribution is included in Downloads.",style=MaterialTheme.typography.bodySmall)}}
 }
}
internal fun roiCoordinates(r:PolarRoi)="${number(abs(r.latitude),2)}° ${if(r.latitude>=0)"N"else"S"} · ${number(r.longitudeEast,2)}° E"
internal fun polarMap(context:Context,north:Boolean,rois:List<PolarRoi>,selected:String):Bitmap {
 val base=atlasBitmap(context,if(north)"north-map.png"else"south-map.png")
 val b=base.copy(Bitmap.Config.ARGB_8888,true);base.recycle();val c=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG);val w=b.width.toFloat();val mid=w*.5f;val radius=w*.43f
 p.color=AColor.WHITE;p.alpha=130;p.strokeWidth=1.2f;p.style=Paint.Style.STROKE
 for(lat in listOf(60.0,70.0,80.0)){val v=PolarProjection.project(if(north)lat else -lat,0.0,north);c.drawCircle(mid,mid,(abs(v.y)*radius).toFloat(),p)}
 for(lon in 0 until 360 step 30){val v=PolarProjection.project(if(north)60.0 else -60.0,lon.toDouble(),north);c.drawLine(mid,mid,mid+(v.x*radius).toFloat(),mid+(v.y*radius).toFloat(),p)}
 p.style=Paint.Style.FILL;p.alpha=255;p.textSize=w*.019f;p.textAlign=Paint.Align.CENTER
 for(lon in 0 until 360 step 90){val v=PolarProjection.project(if(north)60.0 else -60.0,lon.toDouble(),north);c.drawText("${lon}°E",mid+(v.x*radius*1.04).toFloat(),mid+(v.y*radius*1.04).toFloat()+7,p)}
 p.textAlign=Paint.Align.LEFT
 p.textSize=w*.016f
 for(lat in listOf(70.0,80.0)){val v=PolarProjection.project(if(north)lat else -lat,180.0,north);c.drawText("${lat.toInt()}°${if(north)"N"else"S"}",mid+8,mid-(abs(v.y)*radius).toFloat()-5,p)}
 rois.forEachIndexed{i,r->if((r.latitude>0)==north){val v=PolarProjection.project(r.latitude,r.longitudeEast,north);val x=mid+(v.x*radius).toFloat();val y=mid+(v.y*radius).toFloat();p.color=AColor.BLACK;c.drawCircle(x,y,if(r.id==selected)13f else 10f,p);p.color=if(r.id==selected)AColor.YELLOW else AColor.CYAN;c.drawCircle(x,y,if(r.id==selected)9f else 6f,p);p.textSize=w*.025f;p.setShadowLayer(3f,1f,1f,AColor.BLACK);c.drawText("${i+1}",x+13,y-8,p);p.clearShadowLayer()}}
 p.color=AColor.WHITE;p.textSize=w*.018f;c.drawText("MarsEvents · ${if(north)"NORTH"else"SOUTH"} · MOLA terrain / USGS ROI centres",24f,w-32,p);p.textSize=w*.015f;c.drawText("Terrain elevation, not current ice · grey beyond 88°: missing data",24f,w-8,p);return b
}
private data class PolarSeason(val name:String,val northLs:String,val southLs:String,val north:String,val south:String)
private val polarSeasons=listOf(
 PolarSeason("Spring","0–90°","180–270°","Follow seasonal cap recession, the changing edge and possible Olympia detachment. Orbital images reveal frost loss on dunes and scarps.","Follow the shrinking seasonal cap and detached bright remnants. Orbital images may show fans and araneiform activity as CO₂ ice sublimates."),
 PolarSeason("Summer","90–180°","270–360°","Look for the smaller residual water-ice cap and compare its apparent shape at similar geometry. Orbital data reveal troughs and exposed layered terrain.","Look for the small residual bright cap if its tilt is favourable. Spacecraft images reveal residual CO₂ terrain and pits; these are not telescope-scale targets."),
 PolarSeason("Autumn","180–270°","0–90°","Monitor development of the polar hood and reduced surface visibility. Frost begins accumulating as sunlight decreases.","Watch for increasing polar cloud and frost as the hemisphere cools. Declining illumination makes interpretation of apparent cap growth difficult."),
 PolarSeason("Winter","270–360°","90–180°","The polar night and cloud hood limit direct surface observing. Bright haze does not measure the cap underneath; winter frost is best studied with suitable orbital instruments.","Southern polar night favours seasonal CO₂ deposition. Observe any visible hood and limb haze, while recognizing that a hidden surface cap cannot be measured from Earth.")
)
@Composable private fun PolarSeasons(){var north by rememberSaveable{mutableStateOf(true)};val cal=MarsCalendar.at(marsNow());val current=MarsCalendar.hemisphereSeason(cal.solarLongitude,north)
 LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text("A year at the poles",style=MaterialTheme.typography.headlineSmall);Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){FilterChip(north,{north=true},label={Text("Northern seasons")});FilterChip(!north,{north=false},label={Text("Southern seasons")})};Text("Current: $current · Ls ${number(cal.solarLongitude,1)}°");Text("These are tendencies, not live cap boundaries or daily forecasts. Pole tilt, cloud, dust, disk size and local seeing determine what you can actually observe.")}}
  items(polarSeasons){s->Card(colors=CardDefaults.cardColors(containerColor=if(s.name.equals(current,true))MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(s.name+(if(s.name.equals(current,true))" · NOW"else""),style=MaterialTheme.typography.titleLarge);Text("Ls ${if(north)s.northLs else s.southLs}",style=MaterialTheme.typography.labelLarge);Text(if(north)s.north else s.south)}}}
  item{Text("Sources: NASA polar-process imagery; ESA northern-pole observations; BAA Mars observing programme. Full links are in the science chapters and bundled guide.",style=MaterialTheme.typography.bodySmall)}
 }
}
private fun seasonMarkdown(context:Context):String {if(scienceLanguage(context)!="en")return scienceAsset(context,"atlas/polar-seasons.md");return polarSeasons.joinToString("\n\n"){"## ${it.name}\nNorth Ls ${it.northLs}: ${it.north}\nSouth Ls ${it.southLs}: ${it.south}"}}
internal fun roiCsv(rois:List<PolarRoi>)="marker,name,latitude_planetocentric,longitude_east,source\r\n"+rois.mapIndexed{i,r->listOf((i+1).toString(),r.name,r.latitude.toString(),r.longitudeEast.toString(),r.source).joinToString(","){"\""+it.replace("\"","\"\"")+"\""}}.joinToString("\r\n")
@Composable private fun AtlasDownloads(d:AtlasData,polar:Boolean){val context=LocalContext.current;val prefix=if(polar)"polar"else"moon"
 LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(stringResource(R.string.atlas_take_science),style=MaterialTheme.typography.headlineSmall);Text(stringResource(R.string.atlas_download_intro))}}
  item{FileExport(stringResource(R.string.atlas_download_zip),"MarsEvents-$prefix-atlas.zip","application/zip"){atlasZip(context,d,polar)}}
  item{FileExport(stringResource(R.string.atlas_download_guide),"MarsEvents-$prefix-guide.md","text/markdown"){(d.chapters.joinToString("\n\n"){it.markdown()}+if(polar)"\n\n"+seasonMarkdown(context)else"").toByteArray()}}
  item{FileExport(stringResource(R.string.atlas_download_json),"MarsEvents-$prefix-science.json","application/json"){scienceAsset(context,"atlas/$prefix-science.json").toByteArray()}}
  if(polar){
   item{FileExport("Download ROI catalogue · JSON","MarsEvents-polar-rois.json","application/json"){context.assets.open("atlas/polar-rois.json").use{it.readBytes()}}}
   item{FileExport("Download ROI coordinates · CSV","MarsEvents-polar-rois.csv","text/csv"){roiCsv(d.rois).toByteArray()}}
   item{Text("Coordinates use planetocentric latitude and east-positive longitude. These are point locations, not ROI polygons or measured cap edges. CSV is a Mars dataset, not Earth GPS coordinates.",style=MaterialTheme.typography.bodySmall)}
  }
  items(d.photos){p->FileExport("Image · ${p.title}",p.file,"image/jpeg"){context.assets.open("atlas/${p.file}").use{it.readBytes()}}}
 }
}
internal fun atlasZip(context:Context,d:AtlasData,polar:Boolean):ByteArray=ByteArrayOutputStream().use{bytes->
 ZipOutputStream(bytes).use{zip->
  fun add(name:String,b:ByteArray){zip.putNextEntry(ZipEntry(name));zip.write(b);zip.closeEntry()}
  fun asset(name:String){add(name,context.assets.open("atlas/$name").use{it.readBytes()})}
  val chapterFile=if(polar)"polar-science.json"else"moon-science.json";add(chapterFile,scienceAsset(context,"atlas/$chapterFile").toByteArray());asset("atlas-images.json");asset("NOTICE.txt")
  add("guide.md",(d.chapters.joinToString("\n\n"){it.markdown()}+if(polar)"\n\n"+seasonMarkdown(context)else"").toByteArray())
  d.photos.forEach{asset(it.file)}
  if(polar){asset("polar-rois.json");asset("map-provenance.json");add("polar-rois.csv",roiCsv(d.rois).toByteArray());for(north in listOf(true,false)){val b=polarMap(context,north,d.rois,"");try{add(if(north)"north-map.png"else"south-map.png",ByteArrayOutputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray()})}finally{b.recycle()}}}
 };bytes.toByteArray()
}
