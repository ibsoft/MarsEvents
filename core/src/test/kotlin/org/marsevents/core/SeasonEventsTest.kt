package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*

class SeasonEventsTest {
    @Test fun independentlyPublishedJanuary2025OppositionAndRetrogradeDates() {
        // NASA January 2025 Night Sky Notes: opposition Jan 16 UTC; retrograde ends Feb 23 US dates.
        // Validate day scale only; this does not certify second/minute event accuracy.
        val events=(SeasonEvents().find(Instant.parse("2025-01-01T00:00:00Z"),Instant.parse("2025-03-01T00:00:00Z")) as Calculation.Available).value
        assertEquals(LocalDate.parse("2025-01-16"),events.single{it.kind==SeasonEvent.Kind.OPPOSITION}.instant.atOffset(ZoneOffset.UTC).toLocalDate())
        val stop=events.single{it.kind==SeasonEvent.Kind.RETROGRADE_END}.instant
        assertTrue(stop>=Instant.parse("2025-02-23T00:00:00Z")&&stop<Instant.parse("2025-02-25T00:00:00Z"))
        assertTrue(events.zipWithNext().all{(a,b)->a.instant<=b.instant})
        for(e in events.filter{it.solarLongitude!=null}) assertTrue(circularDifference(e.solarLongitude!!,MarsCalendar.at(e.instant).solarLongitude)<0.001)
    }
    @Test fun unsupportedRangeIsNotEmptySuccessAndCancellationPropagates() {
        assertEquals(Calculation.OutOfCoverage,SeasonEvents().find(Instant.parse("1999-01-01T00:00:00Z"),Instant.parse("2000-01-01T00:00:00Z")))
        assertThrows(IllegalStateException::class.java){SeasonEvents().find(Instant.parse("2025-01-01T00:00:00Z"),Instant.parse("2025-02-01T00:00:00Z")){error("cancel")}}
    }
}
