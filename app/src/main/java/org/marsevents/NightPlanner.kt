package org.marsevents

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import org.marsevents.core.Target
import java.time.*

data class PlannedNight(val date:LocalDate,val night:Night?,val windows:List<ObservingWindow>,val samples:List<SkySample>)

@Composable internal fun NightPlanner(result:Calculation<Night>,site:Site,prefs:Preferences,instant:Instant,onTime:(Instant)->Unit) {
    val initial=(result as? Calculation.Available)?.value?.start?.atZone(site.zone)?.toLocalDate() ?: instant.atZone(site.zone).toLocalDate()
    var excluded by rememberSaveable {mutableStateOf(arrayListOf<String>())}
    var progress by remember {mutableFloatStateOf(0f)}
    var days by rememberSaveable {mutableIntStateOf(7)}
    var shift by rememberSaveable(site.id) {mutableIntStateOf(0)}
    var onlyWindows by rememberSaveable {mutableStateOf(false)}
    var upcoming by rememberSaveable {mutableStateOf(false)}
    var expanded by rememberSaveable {mutableStateOf<String?>(null)}
    var minimumMinutes by rememberSaveable {mutableIntStateOf(0)}
    var sort by rememberSaveable {mutableIntStateOf(0)}
    var marsCrossings by rememberSaveable {mutableStateOf(true)}
    var sunCrossings by rememberSaveable {mutableStateOf(true)}
    var custom by rememberSaveable {mutableStateOf(false)}
    var input by rememberSaveable {mutableStateOf("7")}
    var customStart by rememberSaveable {mutableStateOf("")}
    var startInput by rememberSaveable {mutableStateOf("")}
    val start=runCatching {LocalDate.parse(customStart)}.getOrNull() ?: initial.plusDays(shift.toLong())
    val nights by produceState<List<PlannedNight>?>(null,start,days,site,prefs.minAltitude,prefs.maxSun) {
        value=null;progress=0f
        value=withContext(Dispatchers.Default) {
            val engine=AstronomyEngine();val science=MarsScience(engine)
            (0 until days).map {index->
                ensureActive()
                val date=start.plusDays(index.toLong())
                val n=(engine.night(date,Target.MARS,site) as? Calculation.Available)?.value
                val samples=n?.let {science.samples(it.start,it.end,site)} ?: emptyList()
                PlannedNight(date,n,science.windows(samples,maxOf(prefs.minAltitude,site.horizon),prefs.maxSun),samples).also{progress=(index+1).toFloat()/days}
            }
        }
    }
    LazyColumn(Modifier.testTag("night-planner").semantics{stateDescription=if(nights==null)AppText.get(R.string.ui_426)else AppText.get(R.string.ui_427, nights!!.size)},contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {SectionHeading(R.drawable.nav_events,R.string.night_planner)}
        item {Text(stringResource(R.string.night_definition),style=MaterialTheme.typography.bodySmall)}
        item {Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(1,3,7,14,30).forEach {n->FilterChip(days==n,{days=n},label={Text(stringResource(R.string.nights_count,n))})}
            FilterChip(days==273&&customStart=="2026-10-01",{customStart="2026-10-01";days=273},label={Text(AppText.get(R.string.ui_428))})
            FilterChip(customStart.isNotEmpty(),{input=days.toString();startInput=start.toString();custom=true},label={Text(stringResource(R.string.custom_range))})
        }}
        item {Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick={customStart=start.minusDays(days.toLong()).toString()}) {Text(stringResource(R.string.previous_range))}
            TextButton(onClick={customStart="";shift=0}) {Text(stringResource(R.string.selected_night))}
            TextButton(onClick={customStart=start.plusDays(days.toLong()).toString()}) {Text(stringResource(R.string.next_range))}
        }}
        item {Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            FilterChip(onlyWindows,{onlyWindows=!onlyWindows},label={Text(stringResource(R.string.only_windows))})
            FilterChip(upcoming,{upcoming=!upcoming},label={Text(stringResource(R.string.upcoming_selected))})
        }}
        item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.minimum_window,minimumMinutes))
            Slider(minimumMinutes.toFloat(),{minimumMinutes=(it/30).toInt()*30},valueRange=0f..240f,steps=7)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(R.string.sort_date,R.string.sort_duration,R.string.sort_altitude).forEachIndexed{i,label->FilterChip(sort==i,{sort=i},label={Text(stringResource(label))})}
            }
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                FilterChip(marsCrossings,{marsCrossings=!marsCrossings},label={Text(stringResource(R.string.mars_crossings))})
                FilterChip(sunCrossings,{sunCrossings=!sunCrossings},label={Text(stringResource(R.string.sun_crossings))})
            }
        }}
        item {Text(stringResource(R.string.planner_thresholds,number(maxOf(prefs.minAltitude,site.horizon),0),number(prefs.maxSun,0)),style=MaterialTheme.typography.bodySmall)}
        if(nights==null) item {LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth());Text(AppText.get(R.string.ui_429, (progress*days).toInt(), days),style=MaterialTheme.typography.bodySmall)}
        fun include(c:Crossing)=if(c.kind==Crossing.Kind.TARGET_RISE||c.kind==Crossing.Kind.TARGET_SET)marsCrossings else sunCrossings
        val filtered=nights?.map{day->day.copy(windows=day.windows.filter{Duration.between(it.start,it.end).toMinutes()>=minimumMinutes},night=day.night?.let{it.copy(crossings=it.crossings.filter(::include))})}
            ?.filter {(!(onlyWindows||minimumMinutes>0)||it.windows.isNotEmpty())&&(!upcoming||it.night?.end?.isAfter(instant)==true)}
            ?.let{list->when(sort){1->list.sortedByDescending{it.windows.sumOf{w->Duration.between(w.start,w.end).seconds}};2->list.sortedByDescending{it.windows.maxOfOrNull{w->w.peakSampleAltitude} ?: -90.0};else->list}}
        if(!filtered.isNullOrEmpty())item {CalendarTimeline(filtered){customStart=start.toString();onTime(it)}}
        if(filtered!=null) item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            val selected=filtered.filter{it.date.toString() !in excluded}
            Row{TextButton(onClick={excluded=ArrayList(excluded.filterNot{id->filtered.any{it.date.toString()==id}})}){Text(AppText.get(R.string.ui_430))};TextButton(onClick={excluded=ArrayList((excluded+filtered.map{it.date.toString()}).distinct())}){Text(AppText.get(R.string.ui_431))}}
            Text(AppText.get(R.string.ui_432, selected.size),style=MaterialTheme.typography.bodySmall)
            val crossings=selected.flatMap{it.night?.crossings ?: emptyList()}
            FileExport(stringResource(R.string.save_csv),"MarsEvents-nights-$start.csv","text/csv",crossings.isNotEmpty()){Exports.eventsCsv(crossings).toByteArray()}
            val windows=selected.flatMap{it.windows}
            ReminderAction(windows.map{AppText.get(R.string.ui_434) to it.start},site,AppText.get(R.string.ui_435))
            FileExport(stringResource(R.string.save_ics),"MarsEvents-nights-$start.ics","text/calendar",crossings.isNotEmpty()||windows.isNotEmpty()){
                localizedCalendar(crossings.map{Exports.CalendarEntry("${site.id}|${it.kind}|${it.instant}",crossingName(it.kind,Target.MARS),it.instant)}+windows.map{Exports.CalendarEntry("${site.id}|window|${it.start}",AppText.get(R.string.ui_434),it.start,it.end)},Instant.now()).toByteArray()
            }
            FileExport(stringResource(R.string.download_windows),"MarsEvents-windows-$start.csv","text/csv",windows.isNotEmpty()){
                ("start_utc,end_utc,duration_minutes,peak_sample_altitude_deg\r\n"+windows.joinToString("\r\n",postfix="\r\n"){"${it.start},${it.end},${Duration.between(it.start,it.end).toMinutes()},${it.peakSampleAltitude}"}).toByteArray()
            }
        }}
        if(filtered?.isEmpty()==true) item {Text(stringResource(R.string.no_matching_nights))}
        items(filtered ?: emptyList(),key={it.date.toString()}) {day->
            Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Checkbox(day.date.toString() !in excluded,{checked->excluded=ArrayList(if(checked)excluded-day.date.toString() else (excluded+day.date.toString()).distinct())},modifier=Modifier.semantics{contentDescription=AppText.get(R.string.ui_440, day.date)});Text(day.date.toString(),style=MaterialTheme.typography.titleLarge)}
                if(day.night==null) Text(stringResource(R.string.out_of_coverage)) else {
                    Text(stringResource(R.string.window_count,day.windows.size))
                    for(w in day.windows) Text(displayTime(w.start,site,prefs.utc)+" — "+displayTime(w.end,site,prefs.utc)+" · "+number(w.peakSampleAltitude,1)+"°")
                    Row {
                        TextButton(onClick={expanded=if(expanded==day.date.toString())null else day.date.toString()}){Text(stringResource(R.string.night_details))}
                        TextButton(onClick={onTime(day.windows.firstOrNull()?.start ?: day.night.start)}){Text(stringResource(R.string.set_time))}
                    }
                    if(expanded==day.date.toString()) {
                        AltitudePlot(day.samples,instant)
                        Text(stringResource(R.string.crossing_note),style=MaterialTheme.typography.bodySmall)
                        if(day.night.crossings.isEmpty())Text(stringResource(R.string.no_crossing))
                        FileExport(stringResource(R.string.save_ics),"MarsEvents-${day.date}.ics","text/calendar",day.windows.isNotEmpty(),uniform=false){
                            localizedCalendar(day.windows.map{Exports.CalendarEntry("${site.id}|window|${it.start}",AppText.get(R.string.ui_434),it.start,it.end)},Instant.now()).toByteArray()
                        }
                        day.night.crossings.forEach {event->
                            Text(crossingName(event.kind,Target.MARS),style=MaterialTheme.typography.titleSmall)
                            Text(displayTime(event.instant,site,prefs.utc),style=MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }}
        }
    }
    if(custom) {
        val date=runCatching{LocalDate.parse(startInput.trim())}.getOrNull();val count=input.trim().toIntOrNull()
        AlertDialog(onDismissRequest={custom=false},title={Text(stringResource(R.string.custom_range))},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            ValidatedTextField(startInput,{startInput=it},validation={FormInput.date(it,2000,2050)},label={Text(stringResource(R.string.start_date))},singleLine=true)
            ValidatedTextField(input,{input=it},validation={FormInput.integer(it,1,366)},label={Text(stringResource(R.string.range_days))},singleLine=true)
        }},confirmButton={TextButton(enabled=date!=null&&date.year in 2000..2050&&count!=null&&count in 1..366,onClick={customStart=checkNotNull(date).toString();days=checkNotNull(count);custom=false}){Text(stringResource(R.string.apply))}},dismissButton={TextButton(onClick={custom=false}){Text(stringResource(R.string.cancel))}})
    }
}
