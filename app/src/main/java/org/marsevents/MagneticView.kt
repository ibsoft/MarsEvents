package org.marsevents

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.time.Instant

@Composable internal fun MagneticView(g:MarsGeometry,samples:List<SkySample>,site:Site,utc:Boolean,minAltitude:Double,maxSun:Double) {
    val links=LocalUriHandler.current
    var failed by remember{mutableStateOf(false)}
    val map by produceState<MagneticMap?>(null){try{value=withContext(Dispatchers.IO){MagneticMap.bundled()}}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
    val metrics=remember(g,map){map?.visibility(g)}
    val night by produceState<MagneticNight?>(null,map,samples,minAltitude,maxSun,site.horizon) {
        value=null;val field=map
        if(field!=null)value=withContext(Dispatchers.Default){field.night(samples,maxOf(minAltitude,site.horizon),maxSun){ensureActive()}}
    }
    SectionHeading(R.drawable.nav_mars,R.string.magnetic_regions)
    Text(stringResource(R.string.magnetic_model),style=MaterialTheme.typography.bodySmall)
    if(map==null&&!failed)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(failed)Text(stringResource(R.string.out_of_coverage))
    metrics?.let{m->
        Text(stringResource(R.string.magnetic_facing,number(m.facingFraction*100,1)),style=MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.magnetic_night_area,number(m.visibleNightFraction*100,1),number(m.nightDiskFraction*100,3)))
        FileExport(stringResource(R.string.save_csv),"MarsEvents-magnetism-${g.instant.toString().replace(':','-')}.csv","text/csv"){
            "utc,mask_threshold_nt_per_degree,facing_fraction,visible_night_fraction,night_disk_fraction,source\r\n${g.instant},3,${m.facingFraction},${m.visibleNightFraction},${m.nightDiskFraction},NASA_MGS_Connerney2005\r\n".toByteArray()
        }
    }
    val n=night
    if(n!=null) {
        for((label,windows) in listOf(R.string.magnetic_facing_windows to n.facing,R.string.magnetic_night_windows to n.night)) {
            Text(stringResource(label),style=MaterialTheme.typography.titleSmall)
            if(windows.isEmpty())Text(stringResource(R.string.no_feature_window))
            windows.forEach{Text(displayTime(it.start,site,utc)+" — "+displayTime(it.end,site,utc))}
        }
        val entries=n.facing.map{Exports.CalendarEntry("magnetic-face|${site.id}|${it.start}","Mars magnetic regions facing Earth",it.start,it.end)}+
            n.night.map{Exports.CalendarEntry("magnetic-night|${site.id}|${it.start}","Mars night-side magnetic regions",it.start,it.end)}
        FileExport(stringResource(R.string.save_ics),"MarsEvents-magnetic-windows-${g.instant.toString().replace(':','-')}.ics","text/calendar",entries.isNotEmpty()){
            Exports.entriesCalendar(entries,Instant.now()).toByteArray()
        }
    }
    map?.let{field->FileExport(stringResource(R.string.magnetic_data_download),"MarsEvents-NASA-MGS-field.csv","text/csv"){
        buildString{append("latitude_planetocentric_deg,longitude_east_deg,filtered_radial_gradient_nt_per_degree\r\n")
            for(row in 0 until 180)for(col in 0 until 360){val lat=-89.5+row;val east=.5+col;append("$lat,$east,${field.sample(lat,wrapDegrees(-east)) ?: ""}\r\n")}
        }.toByteArray()
    }}
    FileExport("Download selected magnetic region · CSV","MarsEvents-selected-magnetic-region.csv","text/csv"){
        buildString{append("latitude_deg,longitude_west_deg,fractional_area_weight,selection_source\r\n");ReferenceRegion.cells.forEach{append("${it.latitude},${it.longitudeWest},${it.areaWeight},Planetary_Events_NASA_MGS\r\n")}}.toByteArray()
    }
    TextButton(onClick={links.openUri("https://mgs-mager.gsfc.nasa.gov/publications/pnas_102_42_connerney/data/pnas_102_42_connerney_data.html")}){Text("NASA MGS MAG/ER ↗")}
}
