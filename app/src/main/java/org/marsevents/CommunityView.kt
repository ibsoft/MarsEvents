package org.marsevents
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.io.ByteArrayOutputStream
import java.time.*
import kotlin.math.*

internal data class WorldOutline(val land:List<List<Pair<Float,Float>>>,val borders:List<List<Pair<Float,Float>>>)
internal fun worldOutline(text:String):WorldOutline {
    val o=JSONObject(text)
    fun points(a:org.json.JSONArray)=List(a.length()){i->a.getJSONArray(i).let{it.getDouble(0).toFloat() to it.getDouble(1).toFloat()}}
    val land=o.getJSONArray("land");val rings=buildList{for(p in 0 until land.length()){val polygon=land.getJSONArray(p);for(i in 0 until polygon.length())add(points(polygon.getJSONArray(i)))}}
    val borders=o.getJSONArray("borders");return WorldOutline(rings,List(borders.length()){points(borders.getJSONArray(it))})
}
@Composable internal fun CommunityEntry(red:Boolean) {
    var open by rememberSaveable{mutableStateOf(false)}
    MoreAction(AppText.get(R.string.ui_662),R.drawable.nav_sites,onClick={open=true})
    if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(AppText.get(R.string.ui_663),style=MaterialTheme.typography.titleLarge);TextButton(onClick={open=false}){Text(AppText.get(R.string.ui_38))}}
            CommunityContent(red)
        }}
    }
}
@Composable private fun CommunityContent(red:Boolean) {
    val context=LocalContext.current;val links=LocalUriHandler.current
    val feed=rememberPublicFeed("community-sites-v1",CampaignSources.relay+"/sites",CommunityContract::sites)
    val today=remember{LocalDate.now(ZoneOffset.UTC)}
    var from by rememberSaveable{mutableStateOf(today.minusDays(29).toString())};var to by rememberSaveable{mutableStateOf(today.toString())}
    val range=remember(from,to){runCatching{val a=LocalDate.parse(from.trim());val b=LocalDate.parse(to.trim());require(!b.isBefore(a)&&java.time.temporal.ChronoUnit.DAYS.between(a,b)<=3660);a to b}.getOrNull()}
    val dates=range ?: (today.minusDays(29) to today)
    val visits=rememberPublicFeed("community-visits-${dates.first}-${dates.second}",CampaignSources.relay+"/visits?from=${dates.first}&to=${dates.second}",CommunityContract::visits)
    val outline by produceState<WorldOutline?>(null){value=withContext(Dispatchers.IO){context.assets.open("world-outline.json").bufferedReader().use{worldOutline(it.readText())}}}
    var zoom by rememberSaveable{mutableFloatStateOf(1f)};var panX by rememberSaveable{mutableFloatStateOf(0f)};var panY by rememberSaveable{mutableFloatStateOf(0f)}
    var selected by remember{mutableStateOf<PublicSiteGroup?>(null)};var query by rememberSaveable{mutableStateOf("")};var page by rememberSaveable{mutableIntStateOf(0)}
    val groups=remember(feed.value){feed.value?.grouped().orEmpty()}
    val filtered=remember(groups,query){groups.filter{(it.names.joinToString(" ")+" "+it.country).contains(query,true)}}
    LazyColumn(Modifier.testTag("community-list"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(AppText.get(R.string.ui_669),style=MaterialTheme.typography.bodySmall);FeedControls(feed,AppText.get(R.string.ui_670))}}
        if(feed.value!=null) {
            item {Text(AppText.get(R.string.ui_671, groups.size, feed.value!!.sites.size),style=MaterialTheme.typography.titleMedium)}
            item {
                val world=outline
                val bitmap by produceState<Bitmap?>(null,world,groups,red,zoom,panX,panY){if(world!=null)value=withContext(Dispatchers.Default){communityMapBitmap(world,groups,red,1200,zoom,panX,panY)}}
                Canvas(Modifier.fillMaxWidth().aspectRatio(2f).semantics{contentDescription=AppText.get(R.string.ui_672)}
                    .pointerInput(Unit){detectTransformGestures{_,p,z,_->zoom=(zoom*z).coerceIn(1f,6f);panX=(panX+p.x/size.width).coerceIn(-2f,2f);panY=(panY+p.y/size.height).coerceIn(-2f,2f)}}
                    .pointerInput(groups,zoom,panX,panY){detectTapGestures{tap->
                        fun point(s:PublicSiteGroup)=Offset(((.5+s.longitude/360-.5)*zoom+.5+panX).toFloat()*size.width,((.5-s.latitude/180-.5)*zoom+.5+panY).toFloat()*size.height)
                        selected=groups.minByOrNull{(point(it)-tap).getDistance()}?.takeIf{(point(it)-tap).getDistance()<28}
                    }}){bitmap?.let{drawImage(it.asImageBitmap(),dstSize=androidx.compose.ui.unit.IntSize(size.width.toInt(),size.height.toInt()))}}
                Row {TextButton(onClick={zoom=(zoom/1.5f).coerceAtLeast(1f)}){Text("−")};TextButton(onClick={zoom=(zoom*1.5f).coerceAtMost(6f)}){Text("+")};TextButton(onClick={zoom=1f;panX=0f;panY=0f}){Text(AppText.get(R.string.ui_673))}}
                Text(AppText.get(R.string.ui_674),style=MaterialTheme.typography.bodySmall)
            }
            selected?.let{s->item {PublicPlaceCard(s)}}
            item {ValidatedTextField(query,{query=it;page=0},label={Text(AppText.get(R.string.ui_675))},modifier=Modifier.fillMaxWidth(),singleLine=true)}
            items(filtered.drop(page*20).take(20)){s->TextButton(onClick={selected=s}){Text("${s.names.joinToString(" · ").ifEmpty{AppText.get(R.string.ui_676)}} · ${s.country} · ${number(s.latitude,1)}, ${number(s.longitude,1)}")}}
            item {Row {TextButton(onClick={page--},enabled=page>0){Text(AppText.get(R.string.ui_677))};Text("${minOf(page*20+20,filtered.size)} / ${filtered.size}");TextButton(onClick={page++},enabled=(page+1)*20<filtered.size){Text(AppText.get(R.string.ui_678))}}}
            item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)){FileExport(AppText.get(R.string.ui_679),"MarsEvents-public-sites.csv","text/csv"){checkNotNull(feed.value).csv().toByteArray()};FileExport(AppText.get(R.string.ui_680),"MarsEvents-public-sites.json","application/json"){checkNotNull(feed.raw).toByteArray()}}}
            outline?.let{world->item {FileExport(AppText.get(R.string.ui_681),"MarsEvents-community-map.png","image/png") {val b=communityMapBitmap(world,groups,red,1600,zoom,panX,panY);try{ByteArrayOutputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray()}}finally{b.recycle()}}}}
        }
        item {HorizontalDivider();Text(AppText.get(R.string.ui_682),style=MaterialTheme.typography.titleLarge);Text(AppText.get(R.string.ui_683),style=MaterialTheme.typography.bodySmall)}
        item {ValidatedTextField(from,{from=it},validation={FormInput.date(it)},label={Text(AppText.get(R.string.ui_684))},singleLine=true);ValidatedTextField(to,{to=it},showErrors=FormInput.date(from)==null&&FormInput.date(to)==null,validation={FormInput.rangeEnd(from,it,3660)},label={Text(AppText.get(R.string.ui_685))},singleLine=true)}
        item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)){if(range==null)Text(AppText.get(R.string.ui_686),color=MaterialTheme.colorScheme.error) else FeedControls(visits,AppText.get(R.string.ui_687))}}
        visits.value?.let{v->
            item {Text(AppText.get(R.string.ui_689, v.rows.sumOf{it.count.toLong()}, v.rows.map{it.country}.filter{it!="XX"}.distinct().size));v.since?.let{Text(AppText.get(R.string.ui_690, it),style=MaterialTheme.typography.bodySmall)}}
            item {val days=v.daily();val max=days.values.maxOrNull()?.coerceAtLeast(1) ?: 1L
                Canvas(Modifier.fillMaxWidth().height(130.dp).semantics{contentDescription=AppText.get(R.string.ui_691)}){val bw=size.width/days.size.coerceAtLeast(1);days.values.forEachIndexed{i,count->val h=size.height*count/max;drawRect(if(red)androidx.compose.ui.graphics.Color.Red else androidx.compose.ui.graphics.Color(0xFFE7A46F),Offset(i*bw,size.height-h.toFloat()),androidx.compose.ui.geometry.Size((bw-1).coerceAtLeast(1f),h.toFloat()))}}
            }
            items(v.daily().entries.toList()){(date,count)->Text(AppText.get(R.string.ui_692, date, count),style=MaterialTheme.typography.bodySmall)}
            item {Text(v.rows.groupBy{it.country}.entries.sortedByDescending{it.value.sumOf{r->r.count.toLong()}}.joinToString(" · "){"${it.key}: ${it.value.sumOf{r->r.count.toLong()}}"},style=MaterialTheme.typography.bodySmall)}
            item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)){FileExport(AppText.get(R.string.ui_693),"MarsEvents-website-visits.csv","text/csv"){v.csv().toByteArray()};FileExport(AppText.get(R.string.ui_694),"MarsEvents-website-visits.json","application/json"){checkNotNull(visits.raw).toByteArray()}}}
        }
        item {TextButton(onClick={links.openUri("https://planetary-events.github.io/?planet=mars")}){Text(AppText.get(R.string.ui_695))};Text(AppText.get(R.string.ui_696),style=MaterialTheme.typography.bodySmall)}
    }
}
@Composable private fun PublicPlaceCard(s:PublicSiteGroup) {
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(s.names.joinToString(" · ").ifEmpty{AppText.get(R.string.ui_697)},style=MaterialTheme.typography.titleMedium);Text("${number(s.latitude,1)}°, ${number(s.longitude,1)}° · ${s.country}");Text(AppText.get(R.string.ui_698, s.lastVisit ?: AppText.get(R.string.ui_122)),style=MaterialTheme.typography.bodySmall)}}
}
internal fun communityMapBitmap(world:WorldOutline,groups:List<PublicSiteGroup>,red:Boolean,n:Int,zoom:Float=1f,panX:Float=0f,panY:Float=0f):Bitmap {
    require(n in 200..2000);val h=n/2;val b=Bitmap.createBitmap(n,h,Bitmap.Config.ARGB_8888);val c=AndroidCanvas(b);c.drawColor(if(red)AndroidColor.BLACK else AndroidColor.rgb(7,14,27));c.save();c.translate(n*(.5f+panX),h*(.5f+panY));c.scale(zoom,zoom);c.translate(-n*.5f,-h*.5f)
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    fun path(points:List<Pair<Float,Float>>):AndroidPath {val path=AndroidPath();var previous:Float?=null;points.forEach{(lon,lat)->val x=(lon/360+.5f)*n;val y=(.5f-lat/180)*h;if(previous==null||abs(lon-previous!!)>180)path.moveTo(x,y)else path.lineTo(x,y);previous=lon};return path}
    p.color=if(red)AndroidColor.rgb(50,0,0) else AndroidColor.rgb(30,46,68);p.style=Paint.Style.FILL;world.land.forEach{c.drawPath(path(it),p)}
    p.color=if(red)AndroidColor.rgb(105,0,0) else AndroidColor.rgb(69,91,117);p.style=Paint.Style.STROKE;p.strokeWidth=.8f/zoom;world.borders.forEach{c.drawPath(path(it),p)}
    p.color=if(red)AndroidColor.rgb(50,0,0) else AndroidColor.rgb(28,44,61);for(lon in -180..180 step 30){val x=(lon/360f+.5f)*n;c.drawLine(x,0f,x,h.toFloat(),p)};for(lat in -60..60 step 30){val y=(.5f-lat/180f)*h;c.drawLine(0f,y,n.toFloat(),y,p)}
    p.style=Paint.Style.FILL;p.color=if(red)AndroidColor.RED else AndroidColor.rgb(244,169,100)
    groups.forEach{c.drawCircle(((it.longitude/360+.5)*n).toFloat(),((.5-it.latitude/180)*h).toFloat(),4f/zoom,p)}
    c.restore();p.color=if(red)AndroidColor.RED else AndroidColor.LTGRAY;p.textSize=n*.013f;c.drawText(AppText.get(R.string.ui_699),n*.015f,h-n*.012f,p)
    return b
}
