package org.marsevents

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import org.json.*
import org.marsevents.core.*
import java.io.File
import java.time.*
import java.util.UUID

internal class ReminderStore(context:Context) {
 private val file=AtomicFile(File(context.filesDir,"reminders-v1.json"))
 companion object {private val lock=Any()}
 fun load():List<ObservingReminder> = synchronized(lock){read()}
 private fun read():List<ObservingReminder> {
  if(!file.baseFile.exists())return emptyList();require(file.baseFile.length()<=1_048_576)
  val root=JSONObject(String(file.readFully()));require(root.getInt("schema")==1);val a=root.getJSONArray("reminders");require(a.length()<=500)
  return (0 until a.length()).map{i->val o=a.getJSONObject(i);val s=o.optJSONObject("site")?.let{Site(it.getString("id"),it.getString("name"),it.getDouble("lat"),it.getDouble("lon"),it.getDouble("elevation"),it.getString("zone"),it.getDouble("horizon"))}
   ObservingReminder(o.getString("id"),o.getString("title"),Instant.parse(o.getString("event")),Instant.parse(o.getString("due")),s,o.getInt("lead"),o.getBoolean("visible"),o.getDouble("alt"),o.getDouble("sun"),if(o.isNull("quietStart"))null else o.getInt("quietStart"),if(o.isNull("quietEnd"))null else o.getInt("quietEnd"),o.getString("state"))}
 }
 fun update(block:(List<ObservingReminder>)->List<ObservingReminder>):List<ObservingReminder> = synchronized(lock){
  val rows=block(read());require(rows.size<=500&&rows.map{it.id}.distinct().size==rows.size)
  val a=JSONArray();rows.forEach{r->a.put(JSONObject().put("id",r.id).put("title",r.title).put("event",r.event.toString()).put("due",r.due.toString()).put("lead",r.leadMinutes).put("visible",r.onlyVisible).put("alt",r.minAltitude).put("sun",r.maxSun).put("quietStart",r.quietStart ?: JSONObject.NULL).put("quietEnd",r.quietEnd ?: JSONObject.NULL).put("state",r.state).put("site",r.site?.let{s->JSONObject().put("id",s.id).put("name",s.name).put("lat",s.latitude).put("lon",s.longitude).put("elevation",s.elevation).put("zone",s.zoneId).put("horizon",s.horizon)} ?: JSONObject.NULL))}
  val bytes=JSONObject().put("schema",1).put("reminders",a).toString().toByteArray();require(bytes.size<=1_048_576)
  val out=file.startWrite();try{out.write(bytes);file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e};rows
 }
}
internal object ReminderScheduler {
 const val channel="mars_observing_v1"
 fun enabled(c:Context)=c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
 private fun intent(c:Context,id:String,action:String)=Intent(c,ReminderReceiver::class.java).setAction("org.marsevents.reminder.$action").setData(Uri.parse("marsevents://alarm/$id/$action")).putExtra("id",id)
 private fun pending(c:Context,id:String,action:String)=PendingIntent.getBroadcast(c,0,intent(c,id,action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 fun schedule(c:Context,r:ObservingReminder) {if(r.state=="scheduled")c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,maxOf(r.due.toEpochMilli(),System.currentTimeMillis()+1000),pending(c,r.id,"fire"))}
 fun cancel(c:Context,id:String){c.getSystemService(AlarmManager::class.java).cancel(pending(c,id,"fire"));c.getSystemService(NotificationManager::class.java).cancel(id,1)}
 fun create(c:Context,input:ObservingReminder):ObservingReminder {
  require(input.event>Instant.now()&&input.due>Instant.now());require(ReminderRules.observable(input)){"Mars does not meet the selected visibility criteria at this event."}
  var chosen=input
  ReminderStore(c).update {rows->val previous=rows.find{it.event==input.event&&it.title==input.title&&it.site?.id==input.site?.id};chosen=input.copy(id=previous?.id ?: input.id);rows.filterNot{it.id==chosen.id}+chosen}
  schedule(c,chosen);return chosen
 }
 fun reconcile(c:Context) {
  val now=Instant.now();val rows=ReminderStore(c).update{all->all.map{if(it.state=="scheduled"&&it.event.plusSeconds(3600)<now)it.copy(state="expired")else it}}
  rows.filter{it.state=="scheduled"}.forEach{schedule(c,it)}
 }
 @android.annotation.SuppressLint("MissingPermission") // enabled() checks permission immediately before delivery.
 fun receive(c:Context,id:String,action:String) {
  val store=ReminderStore(c);val r=store.load().find{it.id==id} ?: return;val now=Instant.now()
  if(action=="dismiss"){store.update{rows->rows.map{if(it.id==id)it.copy(state="dismissed")else it}};cancel(c,id);return}
  if(action=="snooze"){
   if(now>r.event.plusSeconds(3600))return
   val snoozed=r.copy(due=now.plusSeconds(600),state="scheduled");store.update{rows->rows.map{if(it.id==id)snoozed else it}};cancel(c,id);schedule(c,snoozed);return
  }
  if(r.state!="scheduled")return
  if(now<r.due){schedule(c,r);return}
  val state=when{now>r.event.plusSeconds(3600)->"expired";!enabled(c)->"permission denied";!ReminderRules.mayDeliver(r,now)||!ReminderRules.observable(r)->"suppressed";else->"delivered"}
  store.update{rows->rows.map{if(it.id==id)it.copy(state=state)else it}}
  if(state!="delivered")return
  val manager=c.getSystemService(NotificationManager::class.java);manager.createNotificationChannel(NotificationChannel(channel,"Mars observing reminders",NotificationManager.IMPORTANCE_DEFAULT).apply{description="User-scheduled, best-effort Mars reminders";lockscreenVisibility=Notification.VISIBILITY_PRIVATE})
  val open=Intent(c,MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(Uri.parse(ObservationLinks.create(r.event))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
  val public=Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_orbit).setContentTitle("MarsEvents reminder").setContentText("Open MarsEvents for details").build()
  val notification=Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_orbit).setContentTitle(r.title).setContentText("${r.event.atZone(r.site?.zone ?: ZoneOffset.UTC)} · best-effort reminder").setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(public).setAutoCancel(true)
   .setContentIntent(PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).setDeleteIntent(pending(c,id,"dismiss"))
   .addAction(Notification.Action.Builder(null,"Snooze 10 min",pending(c,id,"snooze")).build()).addAction(Notification.Action.Builder(null,"Dismiss",pending(c,id,"dismiss")).build()).build()
  manager.notify(id,1,notification)
 }
}
class ReminderReceiver:BroadcastReceiver() {
 override fun onReceive(context:Context,intent:Intent) {
  val pending=goAsync();Thread {try{val action=intent.action.orEmpty()
   if(action in setOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,Intent.ACTION_MY_PACKAGE_REPLACED))ReminderScheduler.reconcile(context)
   else if(action.startsWith("org.marsevents.reminder.")){val id=intent.getStringExtra("id") ?: return@Thread;ReminderScheduler.receive(context,id,action.substringAfterLast('.'))}
  }catch(_:Exception){/* Preserve private state; UI displays any read error on next open. */}finally{pending.finish()}}.start()
 }
}
