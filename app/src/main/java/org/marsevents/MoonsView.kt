package org.marsevents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.time.*
import kotlin.math.*

private object MoonData {
    private var cached:MoonScience?=null
    @Synchronized fun load()=cached ?: MoonScience.bundled().also{cached=it}
}
private data class MoonPeakView(val peak:MoonElongation,val altitude:Double?,val sun:Double?)
private data class MoonViewData(val positions:List<MoonPosition>?,val peaks:List<MoonPeakView>?)
@Composable internal fun MoonsView(instant:Instant,night:Night?,site:Site,utc:Boolean,minAltitude:Double,maxSun:Double,onTime:(Instant)->Unit) {
    var failed by remember{mutableStateOf(false)}
    var observable by rememberSaveable{mutableStateOf(false)}
    val links=LocalUriHandler.current
    val names=mapOf(MarsMoon.PHOBOS to stringResource(R.string.phobos),MarsMoon.DEIMOS to stringResource(R.string.deimos))
    val science by produceState<MoonScience?>(null) {
        try{value=withContext(Dispatchers.IO){MoonData.load()}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    val positions=remember(science,instant){science?.positions(instant)}
    val predictions by produceState<List<MoonPeakView>?>(null,science,night,site) {
        value=null
        val calculator=science
        if(calculator!=null&&night!=null)value=withContext(Dispatchers.Default) {
            val engine=AstronomyEngine()
            calculator.elongations(night.start,night.end){ensureActive()}?.map{peak->
                MoonPeakView(peak,(engine.position(org.marsevents.core.Target.MARS,peak.position.instant,site) as? Calculation.Available)?.value?.altitude,
                    (engine.position(org.marsevents.core.Target.SUN,peak.position.instant,site) as? Calculation.Available)?.value?.altitude)
            }
        }
    }
    val data=if(science==null)null else MoonViewData(positions,predictions)
    SectionHeading(R.drawable.nav_mars,R.string.mars_moons)
    Text(stringResource(R.string.moons_note),style=MaterialTheme.typography.bodySmall)
    if(failed)Text(stringResource(R.string.out_of_coverage)) else if(data==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    data?.let {d->
        val positions=d.positions
        if(positions==null)Text(stringResource(R.string.moons_coverage)) else {
            MoonDiagram(positions,names,instant)
            positions.forEach {p->
                Text("${names[p.moon]} · ${number(p.separationArcsec,3)}″",style=MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.moon_offsets,number(p.westArcsec,3),number(p.northArcsec,3)))
                if(p.inShadow)Text("Approximate cylindrical shadow",color=MaterialTheme.colorScheme.primary)
                if(p.behindDisk)Text(stringResource(R.string.moon_behind),color=MaterialTheme.colorScheme.primary)
            }
            FileExport(stringResource(R.string.save_csv),"MarsEvents-moons-${instant.toString().replace(':','-')}.csv","text/csv"){
                ("moon,utc,west_arcsec,north_arcsec,separation_arcsec,behind_mars_disk,cylindrical_shadow_estimate,source\r\n"+positions.joinToString("\r\n",postfix="\r\n"){"${it.moon},${it.instant},${it.westArcsec},${it.northArcsec},${it.separationArcsec},${it.behindDisk},${it.inShadow},JPL_Horizons_mar099"}).toByteArray()
            }
        }
        Text(stringResource(R.string.moon_elongations),style=MaterialTheme.typography.titleMedium)
        FilterChip(observable,{observable=!observable},label={Text(stringResource(R.string.moon_observable))})
        val peaks=d.peaks?.filter{!observable||(it.altitude!=null&&it.altitude>=maxOf(minAltitude,site.horizon)&&it.sun!=null&&it.sun<=maxSun)}
        if(peaks==null)Text(stringResource(R.string.moons_coverage)) else {
            val entries=peaks.map{it.peak.position}
            FileExport(stringResource(R.string.save_ics),"MarsEvents-elongations-${night?.start.toString().replace(':','-')}.ics","text/calendar",entries.isNotEmpty()){
                Exports.entriesCalendar(entries.map{Exports.CalendarEntry("moon|${it.moon}|${it.instant}","${names[it.moon]} — maximum elongation",it.instant)},Instant.now()).toByteArray()
            }
            FileExport(stringResource(R.string.save_csv),"MarsEvents-elongations-${night?.start.toString().replace(':','-')}.csv","text/csv",entries.isNotEmpty()){
                ("moon,utc,separation_arcsec,mars_altitude_deg,sun_altitude_deg,status\r\n"+peaks.joinToString("\r\n",postfix="\r\n"){val p=it.peak.position;"${p.moon},${p.instant},${p.separationArcsec},${it.altitude ?: ""},${it.sun ?: ""},experimental"}).toByteArray()
            }
            if(peaks.isEmpty())Text(stringResource(R.string.no_season_events))
            peaks.forEach{p->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("${names[p.peak.position.moon]} · ${number(p.peak.position.separationArcsec,2)}″",style=MaterialTheme.typography.titleSmall)
                Text(displayTime(p.peak.position.instant,site,utc))
                Text(stringResource(R.string.moon_peak_altitudes,p.altitude?.let{number(it,1)} ?: "—",p.sun?.let{number(it,1)} ?: "—"))
                TextButton(onClick={onTime(p.peak.position.instant)}){Text(stringResource(R.string.set_time))}
            }}}
        }
    }
    TextButton(onClick={links.openUri("https://ssd.jpl.nasa.gov/horizons/")}){Text("NASA/JPL Horizons ↗")}
}
@Composable private fun MoonDiagram(positions:List<MoonPosition>,names:Map<MarsMoon,String>,instant:Instant) {
    val primary=MaterialTheme.colorScheme.primary;val secondary=MaterialTheme.colorScheme.onSurfaceVariant
    val description=stringResource(R.string.moon_diagram_description)
    val radius=remember(instant){(MarsScience().geometry(instant) as? Calculation.Available)?.value?.diameterArcsec?.div(2) ?: 0.0}
    Canvas(Modifier.fillMaxWidth().height(220.dp).semantics{contentDescription=description}) {
        val range=max(radius*2,positions.maxOf{it.separationArcsec}*1.35);val scale=min(size.width,size.height)*.4/range
        drawLine(secondary.copy(alpha=.25f),Offset(0f,center.y),Offset(size.width,center.y))
        drawLine(secondary.copy(alpha=.25f),Offset(center.x,0f),Offset(center.x,size.height))
        drawCircle(primary.copy(alpha=.5f),(radius*scale).toFloat(),center)
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=secondary.toArgb();textSize=12.dp.toPx();textAlign=android.graphics.Paint.Align.CENTER}
        drawContext.canvas.nativeCanvas.drawText("N",center.x,14.dp.toPx(),paint)
        drawContext.canvas.nativeCanvas.drawText("W",size.width-12.dp.toPx(),center.y-6.dp.toPx(),paint)
        positions.forEach{p->
            val point=Offset(center.x+(p.westArcsec*scale).toFloat(),center.y-(p.northArcsec*scale).toFloat())
            drawCircle(primary,4.dp.toPx(),point,style=if(p.behindDisk)Stroke(1.dp.toPx()) else androidx.compose.ui.graphics.drawscope.Fill)
            drawContext.canvas.nativeCanvas.drawText(names[p.moon].orEmpty(),point.x,point.y+18.dp.toPx(),paint)
        }
    }
}
