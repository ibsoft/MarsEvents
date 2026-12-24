package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class ReminderTest {
 @Test fun quietHoursUseSavedSiteZoneAcrossDstFold() {
  val zone=ZoneId.of("Europe/Athens")
  assertTrue(ReminderRules.quiet(Instant.parse("2026-10-25T00:30:00Z"),zone,22,7))
  assertTrue(ReminderRules.quiet(Instant.parse("2026-10-25T01:30:00Z"),zone,22,7))
  assertFalse(ReminderRules.quiet(Instant.parse("2026-10-25T05:30:00Z"),zone,22,7))
  assertFalse(ReminderRules.quiet(Instant.EPOCH,zone,7,7))
 }
 @Test fun neverDeliverEarlyOrStaleOrDismissed() {
  val event=Instant.parse("2026-12-24T20:00:00Z");val r=ObservingReminder("synthetic","Synthetic reminder",event,event.minusSeconds(900),null,15,false,20.0,-12.0,null,null)
  assertFalse(ReminderRules.mayDeliver(r,r.due.minusSeconds(1)));assertTrue(ReminderRules.mayDeliver(r,r.due))
  assertFalse(ReminderRules.mayDeliver(r,event.plusSeconds(3601)));assertFalse(ReminderRules.mayDeliver(r.copy(state="dismissed"),r.due))
  assertFalse(ReminderRules.observable(r.copy(onlyVisible=true)))
 }
}
