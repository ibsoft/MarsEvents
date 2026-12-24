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
    var status by mutableStateOf("Not loaded. Refresh to connect.")
    var retryAt:Instant=Instant.EPOCH
    var refresh:()->Unit={}
}
@Composable internal fun <T> rememberPublicFeed(name:String,url:String,decode:(String)->T):FeedState<T> {
    val context=LocalContext.current;val scope=rememberCoroutineScope();val state=remember(name){FeedState<T>()}
    val file=remember(name){AtomicFile(File(context.filesDir,"public-$name.json"))}
    LaunchedEffect(name) {
        val cached=withContext(Dispatchers.IO){runCatching{file.openRead().bufferedReader().use{it.readText()}.let{JSONObject(it)}}.getOrNull()}
        if(cached!=null)try{val raw=cached.getString("body");val value=withContext(Dispatchers.Default){decode(raw)};state.raw=raw;state.value=value;state.received=Instant.parse(cached.getString("received"));state.status="Saved copy — refresh for current data."}catch(e:CancellationException){throw e}catch(_:Exception){state.status="Saved data could not be validated. Refresh to reload."}
    }
    state.refresh={if(!state.busy)scope.launch {
        if(Instant.now()<state.retryAt){state.status="Provider retry time: ${state.retryAt}";return@launch}
        state.busy=true
        try {
            when(val result=withContext(Dispatchers.IO){PublicFeedClient().fetch(url)}) {
                is PublicFeedResult.Success->{
                    val parsed=withContext(Dispatchers.Default){decode(result.text)}
                    withContext(Dispatchers.IO){val out=file.startWrite();try{out.write(JSONObject().put("received",result.received.toString()).put("body",result.text).toString().toByteArray());file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}}
                    state.value=parsed;state.raw=result.text;state.received=result.received;state.status="Updated";state.retryAt=Instant.now().plusSeconds(30)
                }
                is PublicFeedResult.HttpError->{state.retryAt=Instant.now().plusSeconds(result.retryAfterSeconds ?: if(result.status==429)60 else 15);state.status="Provider returned HTTP ${result.status}. Saved data, if present, remain available."}
                PublicFeedResult.Timeout->state.status="Request timed out. Saved data, if present, remain available."
                PublicFeedResult.InvalidData->state.status="Response is invalid or too large. Saved data retained."
                PublicFeedResult.Unavailable->state.status="Connection unavailable. Saved data retained."
            }
        }catch(e:CancellationException){throw e}catch(_:Exception){state.status="Response could not be validated or saved. Last valid data retained."}finally{state.busy=false}
    }}
    return state
}
@Composable internal fun <T> FeedControls(feed:FeedState<T>,label:String) {
    MoreAction(if(feed.busy)"Loading…" else label,R.drawable.ic_download,onClick=feed.refresh,enabled=!feed.busy)
    if(feed.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(feed.status,style=MaterialTheme.typography.bodySmall)
    feed.received?.let{Text("Received ${feedTime(it)}",style=MaterialTheme.typography.labelSmall)}
}

@Composable internal fun CampaignView(site:Site,instant:Instant,red:Boolean,onTime:(Instant)->Unit) {
    val links=LocalUriHandler.current
    val feed=rememberPublicFeed("comea-v1",CampaignSources.bulletin,CampaignContract::decode)
    val alerts=rememberPublicFeed("alerts-v1",CampaignSources.alerts,CampaignContract::alerts)
    var chosen by remember {mutableStateOf<LocalDate?>(null)}
    val evening=instant.atZone(site.zone).let{if(it.hour<12)it.toLocalDate().minusDays(1) else it.toLocalDate()}
    SectionHeading(R.drawable.nav_events,R.string.campaign_section)
    Text("COMEA · Mars observing outlook",style=MaterialTheme.typography.titleLarge)
    Text("Get the latest COMEA outlook without sharing your location. These are campaign planning hypotheses, not detection probabilities.",style=MaterialTheme.typography.bodySmall)
    FeedControls(feed,"Refresh campaign bulletin")
    val bulletin=feed.value
    if(bulletin!=null) {
        Text("Source updated ${feedTime(bulletin.updated)}"+(if(bulletin.stale(Instant.now()))" · STALE" else ""),color=if(bulletin.stale(Instant.now()))MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${bulletin.days.size}-day outlook",style=MaterialTheme.typography.titleMedium)
        Text("${bulletin.days.first().date} — ${bulletin.days.last().date}",style=MaterialTheme.typography.labelMedium)
        val selected=chosen ?: evening
        bulletin.days.chunked(7).forEach {week->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            week.forEach {day->
                val color=androidx.compose.ui.graphics.Color(windColor(day.level.ordinal,red))
                FilledTonalButton(onClick={chosen=day.date},modifier=Modifier.weight(1f).semantics{contentDescription="${day.date} · ${day.level.key} · ${day.level.range}"+(if(day.cme)" · possible CME" else "")+(if(day.previousRotation)" · previous solar rotation forecast" else "")},contentPadding=PaddingValues(2.dp),colors=ButtonDefaults.filledTonalButtonColors(containerColor=if(day.date==selected)MaterialTheme.colorScheme.primaryContainer else if(red)androidx.compose.ui.graphics.Color(0xFF180000) else color,contentColor=if(red)androidx.compose.ui.graphics.Color.Red else androidx.compose.ui.graphics.Color.Black)) {
                    Column {Text(day.date.dayOfMonth.toString());Text(if(day.cme)"CME" else if(day.previousRotation)"↻" else day.level.key.take(1).uppercase(),style=MaterialTheme.typography.labelSmall)}
                }
            }
            repeat(7-week.size){Spacer(Modifier.weight(1f))}
        }}
        val day=bulletin.days.find{it.date==selected}
        if(day==null)Text("No bulletin for the selected evening ($selected). Select a covered date above.") else Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(day.date.toString(),style=MaterialTheme.typography.titleLarge)
            Text("${day.level.key.uppercase()} · ${day.level.range}",style=MaterialTheme.typography.titleMedium)
            if(day.previousRotation)Text("Forecast from the previous solar rotation")
            if(day.cme)Text("Possible CME arrival · ±24 h",color=MaterialTheme.colorScheme.error)
            val g=(MarsScience().geometry(day.date.atTime(18,0).atZone(site.zone).toInstant()) as? Calculation.Available)?.value
            val morning=g?.let{wrapDegrees(it.subSolarLongitudeWest-it.centralMeridianWest+180)-180<0}
            Text("High-altitude clouds: quiet Sun ${if(day.level==SolarWindLevel.CALM)"✓" else "—"}; morning side ${if(morning==true)"✓" else "—"}.")
            Text("Auroral-search hypothesis: fast wind or CME ${if(day.level==SolarWindLevel.HIGH||day.cme)"✓" else "—"}.")
            TextButton(onClick={onTime(day.date.atTime(18,0).atZone(site.zone).toInstant())}){Text("Observe this evening")}
        }}
        val wind=bulletin.maps[selected]
        if(wind!=null) {
            val bitmap by produceState<Bitmap?>(null,wind,red){value=withContext(Dispatchers.Default){campaignMapBitmap(wind,red,720)}}
            bitmap?.let{Image(it.asImageBitmap(),"COMEA solar-wind map for $selected; Sun, Earth, Mars and possible CME arcs",Modifier.fillMaxWidth().aspectRatio(1f))}
            Text("Solar-wind categories: calm <370, normal 370–450, active 450–600, high ≥600 km/s. Black arcs: possible CMEs. Radii in AU. Source: COMEA via Planetary Events.",style=MaterialTheme.typography.bodySmall)
            FileExport("Download solar-wind map · PNG","MarsEvents-COMEA-map-$selected.png","image/png") {val image=campaignMapBitmap(wind,red,1200);try{ByteArrayOutputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it);it.toByteArray()}}finally{image.recycle()}}
            FileExport("Download solar-wind grid · CSV","MarsEvents-COMEA-grid-$selected.csv","text/csv"){
                buildString{append("radius_au,angle_deg,solar_wind_category\r\n");val nr=wind.cells.length/wind.angularCells
                    wind.cells.forEachIndexed{i,c->append("${wind.minimumRadiusAu+(i/wind.angularCells)*(wind.maximumRadiusAu-wind.minimumRadiusAu)/(nr-1)},${-180.0+(i%wind.angularCells)*360.0/wind.angularCells},${SolarWindLevel.entries[c-'0'].key}\r\n")}
                }.toByteArray()
            }
        }
        FileExport("Download bulletin · CSV","MarsEvents-COMEA.csv","text/csv"){bulletin.csv().toByteArray()}
        FileExport("Download source data · JSON","MarsEvents-COMEA.json","application/json"){checkNotNull(feed.raw).toByteArray()}
        FileExport("Download campaign outlook · ICS","MarsEvents-COMEA.ics","text/calendar"){
            Exports.entriesCalendar(bulletin.days.map{d->val t=d.date.atTime(12,0).atZone(site.zone).toInstant();Exports.CalendarEntry("comea|${d.date}","COMEA Mars outlook: ${d.level.key}"+(if(d.cme)"; possible CME" else "")+" (hypothesis, not detection)",t,t.plusSeconds(86400))},Instant.now()).toByteArray()
        }
    }
    HorizontalDivider()
    Text("Campaign alerts",style=MaterialTheme.typography.titleLarge)
    FeedControls(alerts,"Refresh last 7 days of alerts")
    alerts.value?.let{messages->
        if(messages.isEmpty())Text("No messages in the successfully retrieved feed.")
        messages.take(20).forEach{m->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("${m.time} · priority ${m.priority}",style=MaterialTheme.typography.labelSmall);Text(m.title,style=MaterialTheme.typography.titleMedium);Text(m.message)}}}
        FileExport("Download alerts · JSONL","MarsEvents-alerts.jsonl","application/x-ndjson"){checkNotNull(alerts.raw).toByteArray()}
    }
    TextButton(onClick={links.openUri("https://ntfy.comea.space/mars-aurora")}){Text("Open alert channel / subscription ↗")}
    TextButton(onClick={links.openUri("https://mars.comea.space/")}){Text("Official COMEA bulletin ↗")}
    TextButton(onClick={links.openUri("https://marsaurora.aeronomie.be/")}){Text("Campaign forum ↗")}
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
    dot(PolarPosition(0.0,0.0),"Sun",AndroidColor.YELLOW);dot(m.earth,"Earth",AndroidColor.rgb(45,133,244));dot(m.mars,"Mars",AndroidColor.rgb(217,70,44))
    p.color=if(red)AndroidColor.RED else AndroidColor.LTGRAY;p.textSize=n*.021f;c.drawText("COMEA · solar-wind outlook · radii in AU",n*.035f,n*.96f,p)
    return b
}
