package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant

class ExportTest {
    private val site=Site("fixture","Synthetic, \"site\"",37.0,23.0,100.0,"Europe/Athens")
    @Test fun backupRoundTripAndCollisionDoesNotOverwrite() {
        assertEquals(listOf(site),SiteBackup.decode(SiteBackup.encode(listOf(site))))
        val different=site.copy(name="Other synthetic site")
        val merged=SiteBackup.merge(listOf(site),listOf(different))
        assertEquals(2,merged.size);assertEquals(site,merged[0]);assertNotEquals(site.id,merged[1].id)
        assertEquals(merged,SiteBackup.merge(merged,listOf(different)))
        assertEquals(listOf(site),SiteBackup.merge(listOf(site),listOf(site)))
    }
    @Test fun malformedAndFutureBackupsAreRejected() {
        val encoded=SiteBackup.encode(listOf(site))
        assertThrows(IllegalArgumentException::class.java){SiteBackup.decode(encoded.replace("\"version\": 1","\"version\": 99"))}
        assertThrows(IllegalArgumentException::class.java){SiteBackup.decode(encoded.replace("37.0","999.0"))}
        assertThrows(IllegalArgumentException::class.java){SiteBackup.decode(" ".repeat(SiteBackup.maxBytes+1))}
    }
    @Test fun calendarUsesUtcStableIdsAndDoesNotExposeCoordinates() {
        val events=listOf(Crossing(Crossing.Kind.TARGET_RISE,Instant.parse("2025-03-30T01:00:00Z")))
        val a=Exports.calendar(events,site.id,Instant.EPOCH);val b=Exports.calendar(events,site.id,Instant.EPOCH.plusSeconds(5))
        assertTrue(a.contains("DTSTART:20250330T010000Z\r\n"))
        assertEquals(a.lines().first{it.startsWith("UID:")},b.lines().first{it.startsWith("UID:")})
        assertFalse(a.contains(site.name));assertFalse(a.contains("37.0"));assertFalse(a.contains("GEO:"))
        assertTrue(a.endsWith("END:VCALENDAR\r\n"))
    }
    @Test fun unicodeIcsFoldingAndCsvEscaping() {
        val value="Ελληνικά 🌌 ".repeat(20);val folded=Exports.fold(value)
        assertTrue(folded.split("\r\n").all{it.toByteArray().size<=75})
        assertEquals(value,folded.replace("\r\n ",""))
        assertEquals("a\\,b\\;c\\nd\\\\e",Exports.icsEscape("a,b;c\nd\\e"))
        assertEquals("\"' =SUM(1,2)\"",Exports.csvCell(" =SUM(1,2)"))
        assertEquals("\"a,\"\"b\"\"\"",Exports.csvCell("a,\"b\""))
    }
}
