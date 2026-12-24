package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class MarsCalendarDisplayTest {
 @Test fun yearAndSolUsePublishedEquinoxes(){
  val start=Instant.parse("2026-09-30T08:16:26Z")
  val first=MarsCalendar.yearDate(start)!!;assertEquals(39,first.year);assertEquals(1,first.solOfYear);assertEquals(668.6,first.yearLengthSols,.1)
  assertEquals(38,MarsCalendar.yearDate(start.minusSeconds(1))!!.year)
  val today=MarsCalendar.yearDate(Instant.parse("2026-12-24T08:30:00Z"))!!;assertEquals(39,today.year);assertEquals(83,today.solOfYear)
  assertEquals(2,MarsCalendar.yearDate(start.plusSeconds(88776))!!.solOfYear)
  assertEquals(40,MarsCalendar.yearDate(Instant.parse("2028-08-17T07:12:24Z"))!!.year)
  assertNull(MarsCalendar.yearDate(Instant.parse("2031-01-01T00:00:00Z")))
 }
 @Test fun nasaWorkedMidnightExample(){val t=Instant.parse("2000-01-06T00:00:00Z");assertEquals(44795.9997604,MarsCalendar.solDate(t),0.000002);assertEquals(23.99425,MarsCalendar.at(t).airyMeanHours,.00002);assertEquals(277.18758,MarsCalendar.at(t).solarLongitude,.0001)}
 @Test fun oppositeHemispheresAndBoundaries(){assertEquals("Spring",MarsCalendar.hemisphereSeason(0.0,true));assertEquals("Autumn",MarsCalendar.hemisphereSeason(0.0,false));assertEquals("Summer",MarsCalendar.hemisphereSeason(90.0,true));assertEquals("Spring",MarsCalendar.hemisphereSeason(180.0,false));assertEquals("Winter",MarsCalendar.hemisphereSeason(359.99,true));assertEquals("Spring",MarsCalendar.hemisphereSeason(360.0,true))}
 @Test fun solAdvancesAtPublishedRate(){val t=Instant.parse("2026-12-24T00:00:00Z");assertEquals(1/1.0274912517,MarsCalendar.solDate(t.plusSeconds(86400))-MarsCalendar.solDate(t),1e-9)}
}
