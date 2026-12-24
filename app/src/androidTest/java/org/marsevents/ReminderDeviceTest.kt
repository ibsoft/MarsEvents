package org.marsevents
import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.Instant
import java.util.UUID
class ReminderDeviceTest {
 @Test fun deduplicatesReconcilesAndSupportsSnoozeDismiss() {
  val instrumentation=InstrumentationRegistry.getInstrumentation();val c=instrumentation.targetContext
  assertTrue(ReminderScheduler.enabled(c))
  val store=ReminderStore(c);val original=store.load();val event=Instant.now().plusSeconds(3600)
  val input=ObservingReminder(UUID.randomUUID().toString(),"Synthetic reminder fixture",event,event.minusSeconds(900),null,15,false,20.0,-12.0,null,null)
  var id=input.id
  try {
   val saved=ReminderScheduler.create(c,input);id=saved.id
   val duplicate=ReminderScheduler.create(c,input.copy(id=UUID.randomUUID().toString()));assertEquals(id,duplicate.id)
   assertEquals(original.size+1,store.load().size);ReminderScheduler.reconcile(c)
   store.update{all->all.map{if(it.id==id)it.copy(due=Instant.now().minusSeconds(1))else it}}
   ReminderScheduler.receive(c,id,"fire");assertEquals("delivered",store.load().first{it.id==id}.state)
   assertTrue(c.getSystemService(NotificationManager::class.java).activeNotifications.any{it.tag==id})
   ReminderScheduler.receive(c,id,"snooze");assertEquals("scheduled",store.load().first{it.id==id}.state)
   val deadline=System.nanoTime()+2_000_000_000L;while(c.getSystemService(NotificationManager::class.java).activeNotifications.any{it.tag==id}&&System.nanoTime()<deadline)Thread.sleep(20)
   assertFalse(c.getSystemService(NotificationManager::class.java).activeNotifications.any{it.tag==id})
   ReminderScheduler.receive(c,id,"dismiss");assertEquals("dismissed",store.load().first{it.id==id}.state)
  }finally{ReminderScheduler.cancel(c,id);store.update{original}}
 }
}
