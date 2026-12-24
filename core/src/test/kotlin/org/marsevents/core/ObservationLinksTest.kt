package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class ObservationLinksTest {
    private val t=Instant.parse("2025-01-15T20:00:00Z")
    @Test fun locationIsOptInAndPersonalNamesAndIdsAreNeverIncluded() {
        assertNull(ObservationLinks.parse(ObservationLinks.create(t)).site)
        val s=Site("private-id","Private observatory",37.9838,23.7275,100.0,"Europe/Athens",3.0)
        val link=ObservationLinks.create(t,s);assertFalse(link.contains("private"));assertFalse(link.contains("Private"))
        val restored=ObservationLinks.parse(link);assertEquals(t,restored.instant);assertEquals(s.latitude,restored.site!!.latitude,0.0);assertEquals(s.zoneId,restored.site.zoneId)
    }
    @Test fun malformedAndPartialLocationsAreRejected() {
        for(link in listOf("https://observe?utc=$t","marsevents://observe?utc=$t&utc=$t","marsevents://observe?utc=$t&lat=1","marsevents://observe?utc=2099-01-01T00:00:00Z","marsevents://observe?utc=$t&extra=x"))
            assertThrows(Exception::class.java){ObservationLinks.parse(link)}
    }
}
