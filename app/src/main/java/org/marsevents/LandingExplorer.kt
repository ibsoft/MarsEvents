package org.marsevents
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RectF
import android.util.AtomicFile
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.io.File
import java.time.Instant
import java.time.Duration
import kotlin.math.*

internal data class MarsMission(val id:String,val name:String,val date:String,val lat:Double?,val lon:Double?,val area:String,val status:String,val detail:String,val source:String)
internal fun missionCatalogue(text:String):List<MarsMission>{val a=JSONObject(text).getJSONArray("missions");return (0 until a.length()).map{i->val o=a.getJSONObject(i);MarsMission(o.getString("id"),o.getString("name"),o.getString("date"),if(o.isNull("lat"))null else o.getDouble("lat"),if(o.isNull("lon"))null else o.getDouble("lon"),o.getString("area"),o.getString("status"),o.getString("detail"),o.getString("source"))}}
@Composable internal fun LandingExplorer(red:Boolean){
 val context=LocalContext.current;val scope=rememberCoroutineScope();val links=LocalUriHandler.current
 var missions by remember{mutableStateOf<List<MarsMission>>(emptyList())};var positions by remember{mutableStateOf<Map<String,RoverPosition>>(emptyMap())};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf("")};var cooldown by remember{mutableLongStateOf(0)}
 var query by rememberSaveable{mutableStateOf("")};var selected by rememberSaveable{mutableStateOf("perseverance")};var zoom by rememberSaveable{mutableFloatStateOf(1f)}
 val files=remember{File(context.filesDir,"rover-positions").apply{mkdirs()}}
 LaunchedEffect(Unit){try{withContext(Dispatchers.IO){
  val catalogue=missionCatalogue(scienceAsset(context,"mars-missions.json"))
  val bundled=JSONObject(context.assets.open("position-metadata.json").bufferedReader().use{it.readText()})
  val p=RoverPositions.urls.keys.associateWith{id->val cached=File(files,"$id.json");runCatching{require(cached.length()<=300000);val o=JSONObject(String(AtomicFile(cached).readFully()));RoverPositions.decode(o.getString("data"),Instant.parse(o.getString("received")))}.getOrElse{RoverPositions.decode(context.assets.open("position-$id.json").bufferedReader().use{it.readText()},Instant.parse(bundled.getString(id)))}}
  withContext(Dispatchers.Main){missions=catalogue;positions=p}
 }}catch(e:CancellationException){throw e}catch(_:Exception){message=AppText.get(R.string.ui_454)}}
 LaunchedEffect(cooldown){if(cooldown>0){delay(cooldown*1000);cooldown=0}}
 val shown=remember(missions,query){missions.filter{foldSearch(it.name+" "+it.area+" "+it.status+" "+it.detail).contains(foldSearch(query.trim()))}}
 val active=missions.find{it.id==selected};val current=positions[selected]
 val centreLat=if(zoom>1)current?.latitude ?: active?.lat ?: 0.0 else 0.0;val centreLon=if(zoom>1)current?.longitude ?: active?.lon ?: 0.0 else 0.0
 val map by produceState<Bitmap?>(null,missions,positions,selected,zoom,red){if(missions.isNotEmpty())value=withContext(Dispatchers.Default){landingMap(MarsTexture.load(context),missions,positions,selected,zoom,centreLat,centreLon,red)}}
 LazyColumn(Modifier.testTag("landing-explorer"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Text(AppText.get(R.string.ui_456),style=MaterialTheme.typography.headlineMedium);Text(AppText.get(R.string.ui_457),style=MaterialTheme.typography.bodySmall)}
  item{ValidatedTextField(query,{query=it},maxLength=100,label={Text(AppText.get(R.string.ui_458))},modifier=Modifier.fillMaxWidth(),singleLine=true)}
  item{map?.let{Image(it.asImageBitmap(),AppText.get(R.string.ui_459),Modifier.fillMaxWidth().aspectRatio(1.75f))} ?: LinearProgressIndicator(Modifier.fillMaxWidth())}
  item{Text(AppText.get(R.string.ui_460, number(zoom.toDouble(),0)));Slider(zoom,{zoom=it},valueRange=1f..64f);TextButton(onClick={zoom=1f}){Text(AppText.get(R.string.ui_461))}}
  item{Column(verticalArrangement=Arrangement.spacedBy(12.dp)){MoreAction(AppText.get(R.string.ui_462),R.drawable.ic_location,enabled=!busy&&cooldown==0L,onClick={scope.launch{busy=true;message="";var updated=0
   try{for((id,url) in RoverPositions.urls){ensureActive();when(val result=withContext(Dispatchers.IO){PublicFeedClient().fetch(url)}){
    is PublicFeedResult.Success->{val position=runCatching{RoverPositions.decode(result.text,result.received)}.getOrNull();if(position==null){message=AppText.get(R.string.ui_463);continue}
     withContext(Dispatchers.IO){val f=AtomicFile(File(files,"$id.json"));val out=f.startWrite();try{out.write(JSONObject().put("received",result.received.toString()).put("data",result.text).toString().toByteArray());f.finishWrite(out)}catch(e:Exception){f.failWrite(out);throw e}}
     positions=positions+(id to position);updated++}
    is PublicFeedResult.HttpError->{message=AppText.get(R.string.ui_464, result.status);if(result.status==429){cooldown=result.retryAfterSeconds ?: 60;break}}
    PublicFeedResult.Timeout->message=AppText.get(R.string.ui_465)
    else->message=AppText.get(R.string.ui_466)
   }};if(updated==3)message=AppText.get(R.string.ui_467)}
   catch(e:CancellationException){throw e}catch(_:Exception){message=AppText.get(R.string.ui_468)}finally{busy=false}
  }});Text(AppText.get(R.string.ui_469),style=MaterialTheme.typography.bodySmall)}}
  if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  if(message.isNotEmpty())item{Text(message)}
  if(shown.isEmpty()&&missions.isNotEmpty())item{Text(AppText.get(R.string.ui_470))}
  items(shown,key={it.id}){m->Card(onClick={selected=m.id},colors=CardDefaults.cardColors(containerColor=if(m.id==selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("${missions.indexOf(m)+1} · ${m.name}",style=MaterialTheme.typography.titleLarge);Text("${m.date} · ${m.area}",style=MaterialTheme.typography.labelLarge);Text(m.status,style=MaterialTheme.typography.titleMedium)
   Text(m.lat?.let{AppText.get(R.string.ui_471, number(it,4), number(m.lon!!,4))} ?: AppText.get(R.string.ui_472))
   positions[m.id]?.let{p->Text(AppText.get(R.string.ui_473, number(p.latitude,6), number(p.longitude,6), p.sol) ,style=MaterialTheme.typography.titleMedium);p.reportedEarthDate?.let{Text(AppText.get(R.string.ui_474, it))};Text(AppText.get(R.string.ui_475, p.received),style=MaterialTheme.typography.bodySmall);if(Duration.between(p.received,Instant.now()).toDays()>=7)Text(AppText.get(R.string.ui_476),style=MaterialTheme.typography.bodySmall)}
   Text(m.detail);TextButton(onClick={links.openUri(m.source)}){Text(AppText.get(R.string.ui_477))}
   if(m.id in RoverPositions.urls)TextButton(onClick={links.openUri(if(m.id=="curiosity")"https://science.nasa.gov/mission/msl-curiosity/location-map/"else"https://science.nasa.gov/mission/mars-2020-perseverance/location-map/")}){Text(AppText.get(R.string.ui_479))}
  }}}
  item{FileExport(AppText.get(R.string.ui_480),"MarsEvents-landing-map.png","image/png",map!=null){val b=landingMap(MarsTexture.load(context),missions,positions,selected,zoom,centreLat,centreLon,red);try{java.io.ByteArrayOutputStream().use{out->check(b.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}finally{b.recycle()}}}
  item{FileExport(AppText.get(R.string.ui_481),"MarsEvents-mission-locations.csv","text/csv",missions.isNotEmpty()){buildString{append("mission,landing_date,landing_lat_n,landing_lon_e,latest_lat_n,latest_lon_e,mission_sol,retrieved_utc,source\r\n");missions.forEach{m->val p=positions[m.id];append(listOf(m.name,m.date,m.lat,m.lon,p?.latitude,p?.longitude,p?.sol,p?.received,m.source).joinToString(","){"\""+it?.toString().orEmpty().replace("\"","\"\"")+"\""});append("\r\n")}}.toByteArray()}}
  item{FileExport(AppText.get(R.string.ui_483),"MarsEvents-reported-positions.json","application/json",positions.isNotEmpty()){val records=org.json.JSONArray();positions.forEach{(id,p)->records.put(JSONObject().put("mission",id).put("latitude_north",p.latitude).put("longitude_east",p.longitude).put("mission_sol",p.sol).put("reported_earth_date",p.reportedEarthDate ?: JSONObject.NULL).put("retrieved_utc",p.received.toString()).put("source",RoverPositions.urls[id]))};JSONObject().put("not_live_tracking",true).put("positions",records).toString(2).toByteArray()}}
  item{FileExport(AppText.get(R.string.ui_492),"MarsEvents-missions.json","application/json"){scienceAsset(context,"mars-missions.json").toByteArray()}}
  item{Text(AppText.get(R.string.ui_493),style=MaterialTheme.typography.bodySmall)}
 }
}
internal fun landingMap(texture:MarsSurface,missions:List<MarsMission>,positions:Map<String,RoverPosition>,selected:String,zoom:Float,lat:Double,lon:Double,red:Boolean):Bitmap {
 val b=Bitmap.createBitmap(1400,800,Bitmap.Config.ARGB_8888);val c=Canvas(b);c.drawColor(Color.BLACK);val p=Paint(Paint.ANTI_ALIAS_FLAG);val src=Bitmap.createBitmap(texture.pixels,texture.width,texture.height,Bitmap.Config.ARGB_8888)
 if(red)p.colorFilter=android.graphics.ColorMatrixColorFilter(floatArrayOf(1f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,1f,0f))
 c.save();c.clipRect(0f,0f,1400f,700f)
 fun x(v:Double)=((v-lon)*1400/360*zoom+700).toFloat()
 fun y(v:Double)=((lat-v)*700/180*zoom+350).toFloat()
 for(offset in -1..1)c.drawBitmap(src,null,RectF(x(-180.0+360*offset),y(90.0),x(180.0+360*offset),y(-90.0)),p)
 p.colorFilter=null;p.color=if(red)Color.RED else Color.WHITE;p.alpha=65;p.strokeWidth=1f
 for(l in -180..180 step 30)c.drawLine(x(l.toDouble()),0f,x(l.toDouble()),700f,p)
 for(l in -90..90 step 30)c.drawLine(0f,y(l.toDouble()),1400f,y(l.toDouble()),p)
 p.alpha=255;p.textSize=22f
 missions.forEachIndexed{i,m->if(m.lat!=null&&m.lon!=null){val xx=x(m.lon);val yy=y(m.lat);p.color=if(red)Color.RED else if(m.id==selected)Color.YELLOW else Color.WHITE;c.drawCircle(xx,yy,if(m.id==selected)10f else 6f,p);c.drawText("${i+1}",xx+10,yy-9,p)}}
 positions.forEach{(id,pos)->p.color=if(red)Color.RED else Color.CYAN;val xx=x(pos.longitude);val yy=y(pos.latitude);c.save();c.rotate(45f,xx,yy);c.drawRect(xx-6,yy-6,xx+6,yy+6,p);c.restore()}
 c.restore();src.recycle();p.color=if(red)Color.RED else Color.WHITE;p.textSize=23f;c.drawText(AppText.get(R.string.ui_494),18f,735f,p);p.textSize=20f;c.drawText(AppText.get(R.string.ui_495, selected),18f,770f,p);return b
}
