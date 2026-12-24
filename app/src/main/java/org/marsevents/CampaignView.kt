package org.marsevents

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import android.util.AtomicFile
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.*
import kotlin.math.*

internal fun feedTime(t:Instant)=DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm 'UTC'").withZone(ZoneOffset.UTC).format(t)

internal class FeedState<T> {
    var value by mutableStateOf<T?>(null)
    var raw by mutableStateOf<String?>(null)
    var received by mutableStateOf<Instant?>(null)
    var busy by mutableStateOf(false)
    var status by mutableStateOf(AppText.get(R.string.ui_497))
    var retryAt:Instant=Instant.EPOCH
    var refresh:()->Unit={}
}
@Composable internal fun <T> rememberPublicFeed(name:String,url:String,decode:(String)->T):FeedState<T> {
    val context=LocalContext.current;val scope=rememberCoroutineScope();val state=remember(name){FeedState<T>()}
    val file=remember(name){AtomicFile(File(context.filesDir,"public-$name.json"))}
    LaunchedEffect(name) {
        val cached=withContext(Dispatchers.IO){runCatching{file.openRead().bufferedReader().use{it.readText()}.let{JSONObject(it)}}.getOrNull()}
        if(cached!=null)try{val raw=cached.getString("body");val value=withContext(Dispatchers.Default){decode(raw)};state.raw=raw;state.value=value;state.received=Instant.parse(cached.getString("received"));state.status=AppText.get(R.string.ui_499)}catch(e:CancellationException){throw e}catch(_:Exception){state.status=AppText.get(R.string.ui_500)}
    }
    state.refresh={if(!state.busy)scope.launch {
        if(Instant.now()<state.retryAt){state.status=AppText.get(R.string.ui_501, state.retryAt);return@launch}
        state.busy=true
        try {
            when(val result=withContext(Dispatchers.IO){PublicFeedClient().fetch(url)}) {
                is PublicFeedResult.Success->{
                    val parsed=withContext(Dispatchers.Default){decode(result.text)}
                    withContext(Dispatchers.IO){val out=file.startWrite();try{out.write(JSONObject().put("received",result.received.toString()).put("body",result.text).toString().toByteArray());file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}}
                    state.value=parsed;state.raw=result.text;state.received=result.received;state.status=AppText.get(R.string.ui_502);state.retryAt=Instant.now().plusSeconds(30)
                }
                is PublicFeedResult.HttpError->{state.retryAt=Instant.now().plusSeconds(result.retryAfterSeconds ?: if(result.status==429)60 else 15);state.status=AppText.get(R.string.ui_503, result.status)}
                PublicFeedResult.Timeout->state.status=AppText.get(R.string.ui_504)
                PublicFeedResult.InvalidData->state.status=AppText.get(R.string.ui_505)
                PublicFeedResult.Unavailable->state.status=AppText.get(R.string.ui_506)
            }
        }catch(e:CancellationException){throw e}catch(_:Exception){state.status=AppText.get(R.string.ui_507)}finally{state.busy=false}
    }}
    return state
}
@Composable internal fun <T> FeedControls(feed:FeedState<T>,label:String) {
    MoreAction(if(feed.busy)AppText.get(R.string.ui_508) else label,R.drawable.ic_download,onClick=feed.refresh,enabled=!feed.busy)
    if(feed.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(feed.status,style=MaterialTheme.typography.bodySmall)
    feed.received?.let{Text(AppText.get(R.string.ui_509, feedTime(it)),style=MaterialTheme.typography.labelSmall)}
}

@Composable internal fun CampaignView(site:Site,instant:Instant,red:Boolean,onTime:(Instant)->Unit) {
    val links=LocalUriHandler.current
    val feed=rememberPublicFeed("comea-v1",CampaignSources.bulletin,CampaignContract::decode)
    val alerts=rememberPublicFeed("alerts-v1",CampaignSources.alerts,CampaignContract::alerts)
    var chosen by remember {mutableStateOf<LocalDate?>(null)}
    val evening=instant.atZone(site.zone).let{if(it.hour<12)it.toLocalDate().minusDays(1) else it.toLocalDate()}
    SectionHeading(R.drawable.nav_events,R.string.campaign_section)
    Text(AppText.get(R.string.ui_512),style=MaterialTheme.typography.titleLarge)
    Text(AppText.get(R.string.ui_513),style=MaterialTheme.typography.bodySmall)
    FeedControls(feed,AppText.get(R.string.ui_514))
    val bulletin=feed.value
    if(bulletin!=null) {
        Text(AppText.get(R.string.ui_515, feedTime(bulletin.updated))+(if(bulletin.stale(Instant.now()))AppText.get(R.string.ui_516) else ""),color=if(bulletin.stale(Instant.now()))MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(AppText.get(R.string.ui_517, bulletin.days.size),style=MaterialTheme.typography.titleMedium)
        Text("${bulletin.days.first().date} — ${bulletin.days.last().date}",style=MaterialTheme.typography.labelMedium)
        val selected=chosen ?: evening
        bulletin.days.chunked(7).forEach {week->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            week.forEach {day->
                val color=androidx.compose.ui.graphics.Color(windColor(day.level.ordinal,red))
                FilledTonalButton(onClick={chosen=day.date},modifier=Modifier.weight(1f).semantics{contentDescription="${day.date} · ${AppText.known(day.level.key)} · ${day.level.range}"+(if(day.cme)AppText.get(R.string.ui_518) else "")+(if(day.previousRotation)AppText.get(R.string.ui_519) else "")},contentPadding=PaddingValues(2.dp),colors=ButtonDefaults.filledTonalButtonColors(containerColor=if(day.date==selected)MaterialTheme.colorScheme.primaryContainer else if(red)androidx.compose.ui.graphics.Color(0xFF180000) else color,contentColor=if(red)androidx.compose.ui.graphics.Color.Red else androidx.compose.ui.graphics.Color.Black)) {
                    Column {Text(day.date.dayOfMonth.toString());Text(if(day.cme)"CME" else if(day.previousRotation)"↻" else AppText.known(day.level.key).take(1).uppercase(),style=MaterialTheme.typography.labelSmall)}
                }
            }
            repeat(7-week.size){Spacer(Modifier.weight(1f))}
        }}
        val day=bulletin.days.find{it.date==selected}
        if(day==null)Text(AppText.get(R.string.ui_521, selected)) else Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(day.date.toString(),style=MaterialTheme.typography.titleLarge)
            Text("${AppText.known(day.level.key).uppercase()} · ${day.level.range}",style=MaterialTheme.typography.titleMedium)
            if(day.previousRotation)Text(AppText.get(R.string.ui_522))
            if(day.cme)Text(AppText.get(R.string.ui_523),color=MaterialTheme.colorScheme.error)
            val g=(MarsScience().geometry(day.date.atTime(18,0).atZone(site.zone).toInstant()) as? Calculation.Available)?.value
            val morning=g?.let{wrapDegrees(it.subSolarLongitudeWest-it.centralMeridianWest+180)-180<0}
            Text(AppText.get(R.string.ui_524, if(day.level==SolarWindLevel.CALM)"✓" else "—", if(morning==true)"✓" else "—"))
            Text(AppText.get(R.string.ui_525, if(day.level==SolarWindLevel.HIGH||day.cme)"✓" else "—"))
            TextButton(onClick={onTime(day.date.atTime(18,0).atZone(site.zone).toInstant())}){Text(AppText.get(R.string.ui_526))}
        }}
        val wind=bulletin.maps[selected]
        if(wind!=null) {
            val bitmap by produceState<Bitmap?>(null,wind,red){value=withContext(Dispatchers.Default){campaignMapBitmap(wind,red,720)}}
            bitmap?.let{Image(it.asImageBitmap(),AppText.get(R.string.ui_527, selected),Modifier.fillMaxWidth().aspectRatio(1f))}
            Text(AppText.get(R.string.ui_528),style=MaterialTheme.typography.bodySmall)
            FileExport(AppText.get(R.string.ui_529),"MarsEvents-COMEA-map-$selected.png","image/png") {val image=campaignMapBitmap(wind,red,1200);try{ByteArrayOutputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray()}}finally{image.recycle()}}
            FileExport(AppText.get(R.string.ui_531),"MarsEvents-COMEA-grid-$selected.csv","text/csv"){
                buildString{append("radius_au,angle_deg,solar_wind_category\r\n");val nr=wind.cells.length/wind.angularCells
                    wind.cells.forEachIndexed{i,c->append("${wind.minimumRadiusAu+(i/wind.angularCells)*(wind.maximumRadiusAu-wind.minimumRadiusAu)/(nr-1)},${-180.0+(i%wind.angularCells)*360.0/wind.angularCells},${SolarWindLevel.entries[c-'0'].key}\r\n")}
                }.toByteArray()
            }
        }
        FileExport(AppText.get(R.string.ui_534),"MarsEvents-COMEA.csv","text/csv"){bulletin.csv().toByteArray()}
        FileExport(AppText.get(R.string.ui_535),"MarsEvents-COMEA.json","application/json"){checkNotNull(feed.raw).toByteArray()}
        FileExport(AppText.get(R.string.ui_536),"MarsEvents-COMEA.ics","text/calendar"){
            localizedCalendar(bulletin.days.map{d->val t=d.date.atTime(12,0).atZone(site.zone).toInstant();Exports.CalendarEntry("comea|${d.date}",AppText.get(R.string.ui_538, AppText.known(d.level.key))+(if(d.cme)AppText.get(R.string.ui_539) else "")+AppText.get(R.string.ui_540),t,t.plusSeconds(86400))},Instant.now()).toByteArray()
        }
    }
    HorizontalDivider()
    Text(AppText.get(R.string.ui_541),style=MaterialTheme.typography.titleLarge)
    FeedControls(alerts,AppText.get(R.string.ui_542))
    alerts.value?.let{messages->
        if(messages.isEmpty())Text(AppText.get(R.string.ui_543))
        messages.take(20).forEach{m->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(AppText.get(R.string.ui_544, m.time, m.priority),style=MaterialTheme.typography.labelSmall);Text(AppText.get(R.string.extra_25),style=MaterialTheme.typography.labelSmall);Text(m.title,style=MaterialTheme.typography.titleMedium);Text(m.message)}}}
        FileExport(AppText.get(R.string.ui_545),"MarsEvents-alerts.jsonl","application/x-ndjson"){checkNotNull(alerts.raw).toByteArray()}
    }
    TextButton(onClick={links.openUri("https://ntfy.comea.space/mars-aurora")}){Text(AppText.get(R.string.ui_546))}
    TextButton(onClick={links.openUri("https://mars.comea.space/")}){Text(AppText.get(R.string.ui_547))}
    TextButton(onClick={links.openUri("https://marsaurora.aeronomie.be/")}){Text(AppText.get(R.string.ui_548))}
}

internal fun windColor(level:Int,red:Boolean):Int=if(red)AndroidColor.rgb(65+level*50,0,0) else listOf(0xffd3e8d3.toInt(),0xffeef2b8.toInt(),0xfffbd08a.toInt(),0xffee8f83.toInt())[level]
internal fun campaignMapBitmap(m:SolarWindMap,red:Boolean,n:Int):Bitmap {
    require(n in 200..1600)
    val b=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);val c=AndroidCanvas(b);c.drawColor(if(red)AndroidColor.rgb(12,0,0) else AndroidColor.rgb(8,12,22))
    val centre=n/2f;val scale=(n*.43)/m.maximumRadiusAu;val nr=m.cells.length/m.angularCells;val dr=(m.maximumRadiusAu-m.minimumRadiusAu)/(nr-1);val angle=360f/m.angularCells
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=(dr*scale+1).toFloat()}
    for(i in 0 until nr) {val radius=((m.minimumRadiusAu+i*dr)*scale).toFloat()
        for(j in 0 until m.angularCells){p.color=windColor(m.cells[i*m.angularCells+j]-'0',red);c.drawArc(centre-radius,centre-radius,centre+radius,centre+radius,180-j*angle-angle/2,angle+.15f,false,p)}
    }
    p.color=if(red)AndroidColor.RED else AndroidColor.BLACK;p.strokeWidth=n*.009f
    m.cmes.forEach{val radius=(it.radiusAu*scale).toFloat();c.drawArc(centre-radius,centre-radius,centre+radius,centre+radius,(-it.angle-it.halfWidth).toFloat(),(2*it.halfWidth).toFloat(),false,p)}
    fun dot(pos:PolarPosition,label:String,color:Int){val t=Math.toRadians(pos.angle);val x=centre+(pos.radiusAu*scale*cos(t)).toFloat();val y=centre-(pos.radiusAu*scale*sin(t)).toFloat();p.style=Paint.Style.FILL;p.color=if(red)AndroidColor.RED else color;c.drawCircle(x,y,n*.012f,p);p.color=if(red)AndroidColor.RED else AndroidColor.WHITE;p.textSize=n*.025f;p.setShadowLayer(3f,1f,1f,AndroidColor.BLACK);c.drawText(label,x+n*.018f,y-n*.016f,p);p.clearShadowLayer()}
    dot(PolarPosition(0.0,0.0),AppText.get(R.string.ui_549),AndroidColor.YELLOW);dot(m.earth,AppText.get(R.string.ui_550),AndroidColor.rgb(45,133,244));dot(m.mars,AppText.get(R.string.ui_551),AndroidColor.rgb(217,70,44))
    p.color=if(red)AndroidColor.RED else AndroidColor.LTGRAY;p.textSize=n*.021f;c.drawText(AppText.get(R.string.ui_552),n*.035f,n*.96f,p)
    return b
}
