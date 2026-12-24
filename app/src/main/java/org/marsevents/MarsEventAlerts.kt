package org.marsevents
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.time.*

internal fun upcomingMarsAlerts(now:Instant,checkCancelled:()->Unit={}):Calculation<List<SeasonEvent>> {
 if(now<AstronomyEngine.first||now>=AstronomyEngine.last)return Calculation.OutOfCoverage
 val end=minOf(now.atOffset(ZoneOffset.UTC).plusYears(3).toInstant(),AstronomyEngine.last)
 val found=mutableListOf<SeasonEvent>();var start=now
 while(start<end){checkCancelled();val stop=minOf(start.plusSeconds(365L*86400),end)
  when(val result=SeasonEvents().find(start,stop,checkCancelled)){is Calculation.Available->found+=result.value;else->return result}
  start=stop
 }
 return Calculation.Available(found.distinctBy{it.kind to it.instant}.sortedBy{it.instant})
}
@Composable internal fun MarsEventAlertsEntry(site:Site?,utc:Boolean){
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction(stringResource(R.string.mars_alerts_title),R.drawable.ic_bell,onClick={open=true})
 if(open)ScienceDialog(stringResource(R.string.mars_alerts_title),{open=false}){MarsEventAlertsScreen(site,utc)}
}
@Composable internal fun MarsEventAlertsScreen(site:Site?,utc:Boolean){
 val now=remember{Instant.now()};var oppositions by rememberSaveable{mutableStateOf(true)}
 val events by produceState<Calculation<List<SeasonEvent>>?>(null){value=try{withContext(Dispatchers.Default){upcomingMarsAlerts(now){ensureActive()}}}catch(e:CancellationException){throw e}catch(_:Exception){Calculation.Unavailable}}
 LazyColumn(Modifier.fillMaxSize().testTag("mars-event-alerts"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Text(stringResource(R.string.mars_alerts_intro))}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(oppositions,{oppositions=true},label={Text(stringResource(R.string.opposition))})
   FilterChip(!oppositions,{oppositions=false},label={Text(stringResource(R.string.mars_alerts_all))})
  }}
  item{RemindersEntry(site,stringResource(R.string.mars_alerts_manage))}
  when(val result=events){
   null->item{LinearProgressIndicator(Modifier.fillMaxWidth())}
   is Calculation.Available->{
    val shown=result.value.filter{it.instant>Instant.now()&&(!oppositions||it.kind==SeasonEvent.Kind.OPPOSITION)}
    item{ReminderAction(shown.map{seasonEventName(it) to it.instant},site,AppText.get(R.string.ui_737))}
    if(shown.isEmpty())item{Text(stringResource(R.string.no_season_events))}
    items(shown,key={"${it.kind}|${it.instant}"}){event->Card(Modifier.fillMaxWidth().testTag("alert-event-${event.kind}")){
     Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
      Text(seasonEventName(event),style=MaterialTheme.typography.titleLarge)
      Text(if(site!=null)displayTime(event.instant,site,utc)else "${event.instant}",color=MaterialTheme.colorScheme.primary)
      Text(AppText.known(event.source),style=MaterialTheme.typography.labelSmall)
      event.description?.let{Text(AppText.known(it))}
      ReminderAction(listOf(seasonEventName(event) to event.instant),site)
     }
    }}
   }
   else->item{Text(stringResource(R.string.out_of_coverage))}
  }
 }
}
