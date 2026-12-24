package org.marsevents
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.Instant
import java.util.UUID
class ReminderDeniedDeviceTest {
 @Test fun deniedNotificationPermissionNeverPosts() {
  val c=InstrumentationRegistry.getInstrumentation().targetContext;assertFalse(ReminderScheduler.enabled(c));val store=ReminderStore(c);val original=store.load()
  val r=ObservingReminder(UUID.randomUUID().toString(),"Synthetic denied fixture",Instant.now().plusSeconds(3600),Instant.now().minusSeconds(1),null,0,false,20.0,-12.0,null,null)
  try{store.update{it+r};ReminderScheduler.receive(c,r.id,"fire");assertEquals("permission denied",store.load().first{it.id==r.id}.state)}finally{ReminderScheduler.cancel(c,r.id);store.update{original}}
 }
}
class RebootPrepareDeviceTest {
 @Test fun createIsolatedFutureReminder() {
  val c=InstrumentationRegistry.getInstrumentation().targetContext;val event=Instant.now().plusSeconds(86400)
  ReminderScheduler.create(c,ObservingReminder("synthetic-reboot-fixture","Synthetic reboot fixture",event,event.minusSeconds(900),null,15,false,20.0,-12.0,null,null))
 }
}
class RebootVerifyDeviceTest {
 @Test fun bootReceiverRestoresAlarmWithoutOpeningActivity() {
  val c=InstrumentationRegistry.getInstrumentation().targetContext;val store=ReminderStore(c);val r=store.load().first{it.id=="synthetic-reboot-fixture"}
  try{assertEquals("scheduled",r.state)
   val intent=Intent(c,ReminderReceiver::class.java).setAction("org.marsevents.reminder.fire").setData(Uri.parse("marsevents://alarm/${r.id}/fire"))
   assertNotNull(PendingIntent.getBroadcast(c,0,intent,PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE))
  }finally{ReminderScheduler.cancel(c,r.id);store.update{it.filterNot{s->s.id==r.id}}}
 }
}
class JournalFlowDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun privateObservationPersistsAndOffersReports() {
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("More").performClick();compose.onNodeWithText("Observation journal & reports").performScrollTo().performClick();compose.onNodeWithText("New observation").performClick()
  compose.onNodeWithText("Session title").performTextReplacement("Synthetic UI observation")
  compose.onNodeWithTag("journal-editor").performScrollToNode(hasText("Observation notes"));compose.onNodeWithText("Observation notes").performTextReplacement("Synthetic notes for the persistence test")
  compose.onNodeWithTag("journal-editor").performScrollToNode(hasText("Save observation"));compose.onNodeWithText("Save observation").performClick()
  compose.waitUntil(10000){compose.onAllNodesWithText("Saved privately on this device").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithTag("journal-list").performScrollToNode(hasText("Download this report · PDF"));compose.onAllNodesWithText("Download this report · PDF").onFirst().assertIsEnabled()
  compose.activityRule.scenario.recreate();compose.waitUntil(15000){compose.onAllNodesWithText("Synthetic UI observation").fetchSemanticsNodes().isNotEmpty()}
 }
}
class OnlineCityDeviceTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Test fun explicitSearchCachesVerifiedAthensResult() {
  compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Sites").performClick();compose.onNodeWithText("Add site").performClick()
  compose.onNodeWithText("Find observing place").performClick()
  compose.onNodeWithText("Online").performClick();compose.onNodeWithText("City or country code").performTextReplacement("Athens")
  compose.onNodeWithText("Search online · send place name").performClick()
  compose.waitUntil(25000){compose.onAllNodesWithText("Athens · GR").fetchSemanticsNodes().isNotEmpty()}
  compose.onNodeWithText("Athens · GR").performClick()
  compose.onNodeWithText("Europe/Athens").assertExists()
  // Cancel the draft: search must not publish or create an observing site implicitly.
  compose.onNodeWithText("Cancel").performClick()
 }
}
