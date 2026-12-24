package org.marsevents

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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

@Composable internal fun ReminderAction(events:List<Pair<String,Instant>>,site:Site?,label:String=AppText.get(R.string.ui_364)) {
 var open by rememberSaveable{mutableStateOf(false)}
 TextButton(enabled=events.isNotEmpty(),onClick={open=true}){Text(label)}
 if(open)ReminderEditor(events,site){open=false}
}
@Composable internal fun RemindersEntry(site:Site?,label:String=AppText.get(R.string.ui_365)) {
 var open by rememberSaveable{mutableStateOf(false)}
 MoreAction(label,R.drawable.ic_bell,onClick={open=true})
 if(open)Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)){Surface(Modifier.fillMaxSize()){
  val context=LocalContext.current;val scope=rememberCoroutineScope();var rows by remember{mutableStateOf<List<ObservingReminder>>(emptyList())};var status by remember{mutableStateOf("")};var refresh by remember{mutableIntStateOf(0)}
  var title by rememberSaveable{mutableStateOf(AppText.get(R.string.ui_202))};var time by rememberSaveable{mutableStateOf(Instant.now().plusSeconds(7200).toString())};var create by remember{mutableStateOf<Instant?>(null)}
  var submitted by rememberSaveable{mutableStateOf(false)}
  val titleIssue=FormInput.text(title.trim(),200,true);val timeIssue=FormInput.instant(time,AstronomyEngine.first,AstronomyEngine.last,true)
  LaunchedEffect(refresh){try{rows=withContext(Dispatchers.IO){ReminderScheduler.reconcile(context);ReminderStore(context).load()}}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_366)}}
  LazyColumn(Modifier.systemBarsPadding(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(AppText.get(R.string.ui_367),style=MaterialTheme.typography.headlineMedium);TextButton(onClick={open=false}){Text(AppText.get(R.string.ui_38))}}}
   item{Text(AppText.get(R.string.ui_368),style=MaterialTheme.typography.bodySmall)}
   item{Text(if(ReminderScheduler.enabled(context))AppText.get(R.string.ui_369)else AppText.get(R.string.ui_370))}
   item{ValidatedTextField(title,{title=it},showErrors=submitted,validation={titleIssue},label={Text(AppText.get(R.string.ui_371))},modifier=Modifier.fillMaxWidth())}
   item{ValidatedTextField(time,{time=it},showErrors=submitted,validation={timeIssue},label={Text(AppText.get(R.string.ui_372))},modifier=Modifier.fillMaxWidth())}
   item{MoreAction(AppText.get(R.string.ui_373),R.drawable.ic_bell,onClick={submitted=true;if(titleIssue==null&&FormInput.instant(time,AstronomyEngine.first,AstronomyEngine.last,true)==null){create=Instant.parse(time.trim())}})}
   if(status.isNotEmpty())item{Text(status)}
   rows.sortedBy{it.event}.forEach{r->item(key=r.id){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Text(r.title,style=MaterialTheme.typography.titleMedium);Text("${r.event.atZone(r.site?.zone ?: ZoneOffset.UTC)}")
    Text(AppText.get(R.string.ui_376, AppText.known(r.state), r.leadMinutes, r.site?.name ?: AppText.get(R.string.ui_375)),style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={scope.launch{try{withContext(Dispatchers.IO){ReminderScheduler.cancel(context,r.id);ReminderStore(context).update{all->all.filterNot{it.id==r.id}}};refresh++}catch(e:CancellationException){throw e}catch(_:Exception){status=AppText.get(R.string.ui_377)}}}){Text(AppText.get(R.string.ui_378))}
   }}}}
   item{TextButton(onClick={refresh++}){Text(AppText.get(R.string.ui_379))}}
  }
  create?.let{ReminderEditor(listOf(title.trim() to it),site){create=null;refresh++}}
 }}
}
@Composable private fun ReminderEditor(events:List<Pair<String,Instant>>,site:Site?,onClose:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope()
 var lead by rememberSaveable{mutableStateOf("15")};var visible by rememberSaveable{mutableStateOf(false)};var quiet by rememberSaveable{mutableStateOf(false)};var quietStart by rememberSaveable{mutableStateOf("22")};var quietEnd by rememberSaveable{mutableStateOf("7")}
 var status by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var complete by remember{mutableStateOf(false)}
 var submitted by rememberSaveable{mutableStateOf(false)}
 fun leadIssue():InputIssue? {
  FormInput.integer(lead,0,10080)?.let{return it}
  return if(events.none{it.second.minusSeconds(lead.trim().toInt()*60L)>Instant.now()&&AstronomyEngine().supported(it.second)})InputIssue(InputIssue.Code.REMINDER_PAST)else null
 }
 fun fieldsValid()=leadIssue()==null&&(!quiet||(FormInput.integer(quietStart,0,23)==null&&FormInput.integer(quietEnd,0,23)==null))
 fun schedule(){submitted=true;if(!fieldsValid())return;scope.launch{busy=true;try{
  val minutes=lead.trim().toInt();require(minutes in 0..10080);val start=if(quiet)quietStart.trim().toInt().also{require(it in 0..23)}else null;val end=if(quiet)quietEnd.trim().toInt().also{require(it in 0..23)}else null
  val now=Instant.now();val candidates=events.filter{it.second.minusSeconds(minutes*60L)>now&&AstronomyEngine().supported(it.second)}
  require(candidates.isNotEmpty()){AppText.get(R.string.ui_380)}
  val counts=withContext(Dispatchers.IO){var saved=0;var omitted=events.size-candidates.size
   candidates.forEach{(title,time)->val reminder=ObservingReminder(UUID.randomUUID().toString(),title.take(200),time,time.minusSeconds(minutes*60L),site,minutes,visible,20.0,-12.0,start,end)
    if(!ReminderRules.observable(reminder)){omitted++}else{ReminderScheduler.create(context,reminder);saved++}}
   saved to omitted}
  status=AppText.get(R.string.ui_381, counts.first, counts.second);complete=true
 }catch(e:CancellationException){throw e}catch(e:Exception){status=e.message?.take(180) ?: AppText.get(R.string.ui_382)}finally{busy=false}}}
 val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)schedule()else status=AppText.get(R.string.ui_383)}
 AlertDialog(onDismissRequest={if(!busy)onClose()},title={Text(AppText.get(R.string.ui_384, events.size))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text(AppText.get(R.string.ui_386, site?.name ?: AppText.get(R.string.ui_385)),style=MaterialTheme.typography.bodySmall)
  ValidatedTextField(lead,{lead=it},showErrors=submitted,validation={leadIssue()},label={Text(AppText.get(R.string.ui_387))},enabled=!busy&&!complete)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(AppText.get(R.string.ui_388),Modifier.weight(1f));Switch(visible,{visible=it},enabled=site!=null&&!busy&&!complete)}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(AppText.get(R.string.ui_389),Modifier.weight(1f));Switch(quiet,{quiet=it},enabled=!busy&&!complete)}
  if(quiet)Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ValidatedTextField(quietStart,{quietStart=it},showErrors=submitted,validation={FormInput.integer(it,0,23)},label={Text(AppText.get(R.string.ui_390))},modifier=Modifier.weight(1f));ValidatedTextField(quietEnd,{quietEnd=it},showErrors=submitted,validation={FormInput.integer(it,0,23)},label={Text(AppText.get(R.string.ui_391))},modifier=Modifier.weight(1f))}
  Text(AppText.get(R.string.ui_392),style=MaterialTheme.typography.bodySmall)
  if(busy)LinearProgressIndicator(Modifier.fillMaxWidth());if(status.isNotEmpty())Text(status)
 }},confirmButton={TextButton(enabled=!busy,onClick={submitted=true;if(complete)onClose()else if(!fieldsValid())Unit else if(ReminderScheduler.enabled(context))schedule()else if(Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS)else status=AppText.get(R.string.ui_393)}){Text(if(complete)AppText.get(R.string.ui_394)else AppText.get(R.string.ui_395))}},dismissButton={TextButton(enabled=!busy,onClick=onClose){Text(AppText.get(R.string.ui_54))}})
}
