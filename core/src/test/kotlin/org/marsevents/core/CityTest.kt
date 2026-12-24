package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.io.StringReader
class CityTest {
    @Test fun accentedAndAlternateNamesWorkWithoutNetworkAndInvalidZonesAreExcluded() {
        val index=CityIndex(StringReader("1\tAthens\tAthens\tΑθήνα,Αθηνα\t37.98\t23.73\tGR\t70\tEurope/Athens\n2\tBad fixture\tBad\tBad\t0\t0\tZZ\t0\tNot/AZone\n"))
        assertEquals("Athens",index.search("αθηνα").single().name)
        assertEquals("Athens",index.search("Athens GR").single().name)
        assertTrue(index.search("Bad").isEmpty());assertTrue(index.search("a").isEmpty())
    }
}
