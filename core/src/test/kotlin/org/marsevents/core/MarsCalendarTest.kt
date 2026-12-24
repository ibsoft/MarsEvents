package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant

class MarsCalendarTest {
    @Test fun publishedNasaMars24WorkedExamples() {
        // NASA GISS Mars24 Algorithm, worked examples II (updated 2025-01-07).
        for((date,expected) in listOf("2000-01-06T00:00:00Z" to doubleArrayOf(277.18758,-5.18774,23.99425),
                "2004-01-03T13:46:31Z" to doubleArrayOf(327.32416,-12.77553,13.16537))) {
            val s=MarsCalendar.at(Instant.parse(date))
            assertEquals(expected[0],s.solarLongitude,0.00002)
            assertEquals(expected[1],s.equationOfTimeDegrees,0.00002)
            assertEquals(expected[2],s.airyMeanHours,0.00002)
        }
    }
    @Test fun leapSecondTableBoundaryAndExpiry() {
        val before=Instant.parse("2016-12-31T23:59:59Z")
        val after=Instant.parse("2017-01-01T00:00:00Z")
        assertEquals(2.0,(TimeScales.ttDays(after)-TimeScales.ttDays(before))*86400,0.0001)
        assertFalse(TimeScales.extrapolated(TimeScales.expiry.minusSeconds(1)))
        assertTrue(TimeScales.extrapolated(TimeScales.expiry))
    }
}
