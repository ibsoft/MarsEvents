package org.marsevents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.Instant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*

@Composable internal fun SurfaceView(g:MarsGeometry,samples:List<SkySample>,site:Site,utc:Boolean,minAltitude:Double,maxSun:Double,onTime:(Instant)->Unit) {
    var selected by rememberSaveable {mutableIntStateOf(31)}
    val predictions by produceState<List<FeatureNight>?>(null,samples,site,minAltitude,maxSun) {
        value=null;value=withContext(Dispatchers.Default){SurfaceFeatures.night(samples,maxOf(minAltitude,site.horizon),maxSun){ensureActive()}}
    }
    SectionHeading(R.drawable.ic_location,R.string.surface_features)
    Text(stringResource(R.string.feature_note),style=MaterialTheme.typography.bodySmall)
    if(predictions==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){SurfaceFeatures.catalogue.forEachIndexed{i,f->FilterChip(selected and (1 shl i)!=0,{selected=selected xor (1 shl i)},label={Text(f.name)})}}
    predictions?.let {all->val nights=all.filterIndexed{i,_->selected and (1 shl i)!=0}
        FileExport(stringResource(R.string.save_csv),"MarsEvents-features-${g.instant.toString().replace(':','-')}.csv","text/csv",nights.isNotEmpty()){Exports.featuresCsv(nights).toByteArray()}
        val entries=nights.flatMap{n->n.transits.map{Exports.CalendarEntry("feature-transit|${n.feature.id}|$it", "Mars ${n.feature.name} central meridian",it)}+n.intervals.map{Exports.CalendarEntry("feature-window|${n.feature.id}|${site.id}|${it.start}","Mars ${n.feature.name} observing window",it.start,it.end)}}
        FileExport(stringResource(R.string.save_ics),"MarsEvents-features.ics","text/calendar",entries.isNotEmpty()){Exports.entriesCalendar(entries,Instant.now()).toByteArray()}
    }
    FileExport("Download planning and USGS coordinates · CSV","MarsEvents-feature-coordinates.csv","text/csv"){
        buildString{append("feature,planning_lat_deg,planning_west_lon_deg,usgs_lat_deg,usgs_west_lon_deg,usgs_source\r\n");SurfaceFeatures.landmarks.forEach{f->val original=SurfaceFeatures.gazetteerLandmarks.single{it.id==f.id};append("${Exports.csvCell(f.name)},${f.latitude},${f.longitudeWest},${original.latitude},${original.longitudeWest},${original.source}\r\n")}}.toByteArray()
    }
    Text(stringResource(R.string.landmark_legend),style=MaterialTheme.typography.titleSmall)
    Text(SurfaceFeatures.landmarks.mapIndexed{i,f->"${i+1}. ${f.name}"}.joinToString(" · "),style=MaterialTheme.typography.bodySmall)
    SurfaceFeatures.catalogue.forEachIndexed {index,f->
        if(selected and (1 shl index)==0)return@forEachIndexed
        val view=SurfaceFeatures.view(g,f);val prediction=predictions?.find{it.feature==f}
        Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("${index+1}. ${f.name}",style=MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.feature_coordinates,number(f.latitude,2),number(f.longitudeWest,2)))
            Text(stringResource(R.string.feature_angles,number(view.centreAngle,1),number(view.solarAltitude,1)))
            Text(stringResource(if(view.visible)R.string.feature_facing_lit else R.string.feature_not_facing_lit),color=MaterialTheme.colorScheme.primary)
            prediction?.let {p->
                p.transits.forEach {t->
                    TextButton(onClick={onTime(t)}){Text(stringResource(R.string.feature_transit,displayTime(t,site,utc)))}
                    FileExport(stringResource(R.string.save_ics),"MarsEvents-${f.id}-${t.toString().replace(':','-')}.ics","text/calendar",uniform=false){
                        Exports.entriesCalendar(listOf(Exports.CalendarEntry("feature-transit|${f.id}|$t","Mars ${f.name} central meridian",t)),Instant.now()).toByteArray()
                    }
                }
                Text(stringResource(R.string.feature_windows),style=MaterialTheme.typography.titleSmall)
                if(p.intervals.isEmpty())Text(stringResource(R.string.no_feature_window))
                p.intervals.forEach {Text(displayTime(it.start,site,utc)+" — "+displayTime(it.end,site,utc))}
            }
        }}
        Spacer(Modifier.height(8.dp))
    }
}
