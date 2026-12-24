package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class CampaignTest {
    private fun fixture()=checkNotNull(javaClass.getResourceAsStream("/comea-live-2026-12-24.json")).bufferedReader().use{it.readText()}
    @Test fun recordedBulletinPreservesDatesFlagsAndPolarMap() {
        val b=CampaignContract.decode(fixture());assertEquals(28,b.days.size)
        val date=LocalDate.parse("2026-12-24");val d=b.days.single{it.date==date}
        assertEquals(SolarWindLevel.ACTIVE,d.level);assertTrue(d.cme);assertFalse(d.previousRotation)
        val map=checkNotNull(b.maps[date]);assertEquals(120,map.angularCells);assertEquals(4800,map.cells.length)
        assertEquals(32.9,map.mars.angle,1e-12);assertEquals(1.642,map.mars.radiusAu,1e-12)
        assertTrue(b.stale(b.updated.plusSeconds(21601)));assertFalse(b.stale(b.updated));assertTrue(b.csv().contains("2026-12-24,active,false,true"))
    }
    @Test fun malformedBulletinsNeverBecomeQuietSunOrEmptySuccess() {
        assertThrows(Exception::class.java){CampaignContract.decode(fixture().replaceFirst("\"active\"","\"unknown\""))}
        assertThrows(Exception::class.java){CampaignContract.decode(fixture().replaceFirst("\"n_theta\":120","\"n_theta\":0"))}
        assertThrows(Exception::class.java){CampaignContract.decode("{\"ok\":true,\"t\":0,\"days\":{}}")}
        assertThrows(Exception::class.java){CampaignContract.decode(fixture()+" garbage")}
    }
    @Test fun syntheticAlertFixtureIsPlainTextAndDeduplicated() {
        val row="""{"id":"synthetic-only","event":"message","time":1798070400,"title":"<b>Synthetic</b>","message":"Test fixture, not a real alert","priority":4,"tags":["test"]}"""
        val messages=CampaignContract.alerts("{\"event\":\"open\"}\n$row\n$row")
        assertEquals(1,messages.size);assertEquals("<b>Synthetic</b>",messages.single().title);assertEquals(4,messages.single().priority)
        assertThrows(Exception::class.java){CampaignContract.alerts(row.replace("\"priority\":4","\"priority\":9"))}
    }
}
