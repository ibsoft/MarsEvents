package org.marsevents

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.time.*
import java.util.UUID

@Composable internal fun ReminderAction(events:List<Pair<String,Instant>>,site:Site?,label:String="Remind me") {
 var open by rememberSaveable{mutableStateOf(false)}
 TextButton(enabled=events.isNotEmpty(),onClick={open=true}){Text(label)}
 if(open)ReminderEditor(events,site){open=false}
}
@Composable internal fun RemindersEntry(site:Site?) {
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction("Observing reminders",R.drawable.ic_bell,onClick={open=true})
 if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){
  val context=LocalContext.current;val scope=rememberCoroutineScope();var rows by remember{mutableStateOf<List<ObservingReminder>>(emptyList())};var status by remember{mutableStateOf("")};var refresh by remember{mutableIntStateOf(0)}
  var title by rememberSaveable{mutableStateOf("Mars observation")};var time by rememberSaveable{mutableStateOf(Instant.now().plusSeconds(7200).toString())};var create by remember{mutableStateOf<Instant?>(null)}
  LaunchedEffect(refresh){try{rows=withContext(Dispatchers.IO){ReminderScheduler.reconcile(context);ReminderStore(context).load()}}catch(e:CancellationException){throw e}catch(_:Exception){status="Reminder data could not be read; existing file is preserved."}}
  LazyColumn(Modifier.systemBarsPadding(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Reminders",style=MaterialTheme.typography.headlineMedium);TextButton(onClick={open=false}){Text("Close")}}}
   item{Text("Android may delay these reminders, especially during battery saving. They are not precise event timers. Reopen after force-stopping the app to restore pending alarms.",style=MaterialTheme.typography.bodySmall)}
   item{Text(if(ReminderScheduler.enabled(context))"Notifications allowed"else"Notifications are disabled; permission is requested when scheduling.")}
   item{OutlinedTextField(title,{title=it.take(200)},label={Text("Reminder title")},modifier=Modifier.fillMaxWidth())}
   item{OutlinedTextField(time,{time=it},label={Text("Event time · UTC ISO 8601")},modifier=Modifier.fillMaxWidth())}
   item{MoreAction("Schedule observation",R.drawable.ic_bell,onClick={try{val t=Instant.parse(time.trim());require(t>Instant.now()&&AstronomyEngine().supported(t)&&title.isNotBlank());create=t}catch(_:Exception){status="Enter a future supported UTC time and title."}})}
   if(status.isNotEmpty())item{Text(status)}
   rows.sortedBy{it.event}.forEach{r->item(key=r.id){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Text(r.title,style=MaterialTheme.typography.titleMedium);Text("${r.event.atZone(r.site?.zone ?: ZoneOffset.UTC)}")
    Text("${r.state} · ${r.leadMinutes} min before · ${r.site?.name ?: "UTC / no site"}",style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={scope.launch{try{withContext(Dispatchers.IO){ReminderScheduler.cancel(context,r.id);ReminderStore(context).update{all->all.filterNot{it.id==r.id}}};refresh++}catch(e:CancellationException){throw e}catch(_:Exception){status="Could not remove reminder."}}}){Text("Cancel / remove")}
   }}}}
   item{TextButton(onClick={refresh++}){Text("Refresh reminder status")}}
  }
  create?.let{ReminderEditor(listOf(title to it),site){create=null;refresh++}}
 }}
}
@Composable private fun ReminderEditor(events:List<Pair<String,Instant>>,site:Site?,onClose:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope()
 var lead by rememberSaveable{mutableStateOf("15")};var visible by rememberSaveable{mutableStateOf(false)};var quiet by rememberSaveable{mutableStateOf(false)};var quietStart by rememberSaveable{mutableStateOf("22")};var quietEnd by rememberSaveable{mutableStateOf("7")}
 var status by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var complete by remember{mutableStateOf(false)}
 fun schedule(){scope.launch{busy=true;try{
  val minutes=lead.toInt();require(minutes in 0..10080);val start=if(quiet)quietStart.toInt().also{require(it in 0..23)}else null;val end=if(quiet)quietEnd.toInt().also{require(it in 0..23)}else null
  val now=Instant.now();val candidates=events.filter{it.second.minusSeconds(minutes*60L)>now&&AstronomyEngine().supported(it.second)}
  require(candidates.isNotEmpty()){"All selected reminder times are in the past."}
  val counts=withContext(Dispatchers.IO){var saved=0;var omitted=events.size-candidates.size
   candidates.forEach{(title,time)->val reminder=ObservingReminder(UUID.randomUUID().toString(),title.take(200),time,time.minusSeconds(minutes*60L),site,minutes,visible,20.0,-12.0,start,end)
    if(!ReminderRules.observable(reminder)){omitted++}else{ReminderScheduler.create(context,reminder);saved++}}
   saved to omitted}
  status="Scheduled ${counts.first}; omitted ${counts.second} past or non-visible events. Best-effort delivery.";complete=true
 }catch(e:CancellationException){throw e}catch(e:Exception){status=e.message?.take(180) ?: "Unable to save reminder. Check the time and fields."}finally{busy=false}}}
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)schedule()else status="Notification permission was denied. No new reminder was scheduled."}
 AlertDialog(onDismissRequest={if(!busy)onClose()},title={Text("Schedule ${events.size} Mars reminder(s)")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("Site snapshot: ${site?.name ?: "none"}. Optional visibility uses Mars ≥20° (or site horizon) and Sun ≤−12° at event time.",style=MaterialTheme.typography.bodySmall)
  OutlinedTextField(lead,{lead=it},label={Text("Minutes before · 0–10080")},enabled=!busy&&!complete)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Only if observable",Modifier.weight(1f));Switch(visible,{visible=it},enabled=site!=null&&!busy&&!complete)}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Quiet hours · suppress alerts",Modifier.weight(1f));Switch(quiet,{quiet=it},enabled=!busy&&!complete)}
  if(quiet)Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(quietStart,{quietStart=it},label={Text("From hour")},modifier=Modifier.weight(1f));OutlinedTextField(quietEnd,{quietEnd=it},label={Text("Until hour")},modifier=Modifier.weight(1f))}
  Text("Android can delay delivery. Quiet hours use the saved site's time zone and can suppress overnight reminders.",style=MaterialTheme.typography.bodySmall)
  if(busy)LinearProgressIndicator(Modifier.fillMaxWidth());if(status.isNotEmpty())Text(status)
 }},confirmButton={TextButton(enabled=!busy,onClick={if(complete)onClose()else if(ReminderScheduler.enabled(context))schedule()else if(Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS)else status="Enable MarsEvents notifications in Android settings first."}){Text(if(complete)"Done"else"Schedule")}},dismissButton={TextButton(enabled=!busy,onClick=onClose){Text("Cancel")}})
}
