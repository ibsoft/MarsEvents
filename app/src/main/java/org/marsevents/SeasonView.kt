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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.time.*

@Composable internal fun EventBrowser(night:Calculation<Night>,site:Site,prefs:Preferences,instant:Instant,onTime:(Instant)->Unit) {
    var season by rememberSaveable {mutableStateOf(false)}
    Column {
        Row(Modifier.padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(!season,{season=false},label={Text(stringResource(R.string.night_planner))})
            FilterChip(season,{season=true},label={Text(stringResource(R.string.season_events))})
        }
        Box(Modifier.weight(1f)) {if(season) SeasonView(site,prefs.utc,instant,onTime) else NightPlanner(night,site,prefs,instant,onTime)}
    }
}
@Composable private fun SeasonView(site:Site,utc:Boolean,instant:Instant,onTime:(Instant)->Unit) {
    var year by rememberSaveable {mutableIntStateOf(instant.atOffset(ZoneOffset.UTC).year.coerceIn(2000,2050))}
    var onlyUpcoming by rememberSaveable {mutableStateOf(false)}
    var categories by rememberSaveable {mutableIntStateOf((1 shl SeasonEvent.Kind.entries.size)-1)}
    var excluded by rememberSaveable(year) {mutableStateOf(arrayListOf<String>())}
    fun key(event:SeasonEvent)="${event.kind}|${event.instant}"
    fun enabled(kind:SeasonEvent.Kind)=categories and (1 shl kind.ordinal)!=0
    val events by produceState<Calculation<List<SeasonEvent>>?>(null,year) {
        value=null
        value=try {withContext(Dispatchers.Default) {
            SeasonEvents().find(LocalDate.of(year,1,1).atStartOfDay().toInstant(ZoneOffset.UTC),LocalDate.of(year+1,1,1).atStartOfDay().toInstant(ZoneOffset.UTC)){ensureActive()}
        }}catch(e:CancellationException){throw e}catch(_:Exception){Calculation.Unavailable}
    }
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {SectionHeading(R.drawable.nav_mars,R.string.season_events)}
        item {Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick={year--},enabled=year>2000){Text("−")}
            Text(year.toString(),style=MaterialTheme.typography.headlineMedium)
            OutlinedButton(onClick={year++},enabled=year<2050){Text("+")}
        }}
        item {Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(onlyUpcoming,{onlyUpcoming=!onlyUpcoming},label={Text(stringResource(R.string.upcoming_selected))})
        }}
        item {Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            SeasonEvent.Kind.entries.forEach {kind->
                FilterChip(enabled(kind),{categories=categories xor (1 shl kind.ordinal)},label={Text(if(kind==SeasonEvent.Kind.SOLAR_LONGITUDE)stringResource(R.string.solar_milestones) else seasonEventName(SeasonEvent(instant,kind)))})
            }
        }}
        item {FileExport(AppText.get(R.string.ui_736),"MarsEvents-reference-key-dates.json","application/json"){org.json.JSONArray(ReferenceSeasonEvents.raw).apply{for(i in 0 until length()){val o=getJSONObject(i);o.put("description",AppText.known(o.getString("description")))}}.toString(2).toByteArray()}}
        item {Text(stringResource(R.string.season_event_note),style=MaterialTheme.typography.bodySmall)}
        when(val result=events) {
            null->item {LinearProgressIndicator(Modifier.fillMaxWidth())}
            is Calculation.Available->{
                val filtered=result.value.filter{(!onlyUpcoming||it.instant>=instant)&&enabled(it.kind)}
                val selected=filtered.filter {key(it) !in excluded}
                item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.selection_count,selected.size,filtered.size),style=MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick={excluded=ArrayList(excluded.filterNot {id->filtered.any {key(it)==id}})}){Text(stringResource(R.string.select_visible))}
                        TextButton(onClick={excluded=ArrayList((excluded+filtered.map(::key)).distinct())}){Text(stringResource(R.string.clear_visible))}
                    }
                    ReminderAction(selected.map{seasonEventName(it) to it.instant},site,AppText.get(R.string.ui_737))
                    FileExport(stringResource(R.string.save_csv),"MarsEvents-season-$year.csv","text/csv",selected.isNotEmpty()){Exports.seasonCsv(selected.map{it.copy(source=AppText.known(it.source),description=it.description?.let(AppText::known))}).toByteArray()}
                    FileExport(stringResource(R.string.save_ics),"MarsEvents-season-$year.ics","text/calendar",selected.isNotEmpty()){
                        localizedCalendar(selected.map {Exports.CalendarEntry("season|${it.kind}|${it.instant}",seasonEventName(it)+(it.solarLongitude?.let{ls->AppText.get(R.string.ui_741, ls)} ?: ""),it.instant)},Instant.now()).toByteArray()
                    }
                }}
                if(filtered.isEmpty())item {Text(stringResource(R.string.no_season_events))}
                items(filtered,key={it.kind.toString()+it.instant}){e->Card(Modifier.fillMaxWidth().testTag("season-event-${e.kind}")) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                        val eventLabel=seasonEventName(e)
                        Checkbox(modifier=Modifier.semantics {contentDescription=eventLabel},checked=key(e) !in excluded,onCheckedChange={checked->excluded=ArrayList(if(checked)excluded-key(e) else (excluded+key(e)).distinct())})
                        Text(seasonEventName(e),style=MaterialTheme.typography.titleMedium)
                    }
                    Text(displayTime(e.instant,site,utc),color=MaterialTheme.colorScheme.primary)
                    e.description?.let{Text(AppText.known(it),style=MaterialTheme.typography.bodySmall)}
                    Text(AppText.known(e.source),style=MaterialTheme.typography.labelSmall)
                    ReminderAction(listOf(seasonEventName(e) to e.instant),site)
                    TextButton(onClick={onTime(e.instant)}){Text(stringResource(R.string.set_time))}
                    FileExport(stringResource(R.string.save_ics),"MarsEvents-${e.kind}-${e.instant.toString().replace(':','-')}.ics","text/calendar",uniform=false){
                        localizedCalendar(listOf(Exports.CalendarEntry("season|${e.kind}|${e.instant}",seasonEventName(e)+(e.solarLongitude?.let{AppText.get(R.string.ui_741, it)} ?: ""),e.instant)),Instant.now()).toByteArray()
                    }
                }}}
            }
            else->item {Text(stringResource(R.string.out_of_coverage))}
        }
    }
}
internal fun seasonEventName(e:SeasonEvent):String=when(e.kind) {
    SeasonEvent.Kind.OPPOSITION->AppText.get(R.string.opposition)
    SeasonEvent.Kind.EAST_QUADRATURE->AppText.get(R.string.east_quadrature)
    SeasonEvent.Kind.WEST_QUADRATURE->AppText.get(R.string.west_quadrature)
    SeasonEvent.Kind.RETROGRADE_START->AppText.get(R.string.retrograde_start)
    SeasonEvent.Kind.RETROGRADE_END->AppText.get(R.string.retrograde_end)
    SeasonEvent.Kind.CLOSEST_APPROACH->AppText.get(R.string.closest_approach)
    SeasonEvent.Kind.APHELION->AppText.get(R.string.aphelion)
    SeasonEvent.Kind.MAX_PHASE->AppText.get(R.string.max_phase)
    SeasonEvent.Kind.SOLAR_LONGITUDE->"Ls ${number(e.solarLongitude ?: 0.0,0)}°"
}
