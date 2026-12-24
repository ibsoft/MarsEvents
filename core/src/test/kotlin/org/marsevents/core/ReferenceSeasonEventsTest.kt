package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class ReferenceSeasonEventsTest {
 @Test fun publishedFourteenDatesReplaceSeasonSearchAndAreRangeClipped() {
  val events=ReferenceSeasonEvents.events;assertEquals(14,events.size)
  assertEquals(2,events.count{it.kind==SeasonEvent.Kind.MAX_PHASE})
  assertTrue(events.any{it.solarLongitude==60.0});assertTrue(events.any{it.solarLongitude==120.0})
  val results=(SeasonEvents().find(ReferenceEphemeris.first,ReferenceEphemeris.last) as Calculation.Available).value
  assertEquals(events,results)
  val start=events[3].instant;val end=events[6].instant
  assertEquals(events.subList(3,6),(SeasonEvents().find(start,end) as Calculation.Available).value)
 }
}
