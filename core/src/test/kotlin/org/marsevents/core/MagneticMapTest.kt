package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class MagneticMapTest {
    @Test fun publishedNasaCellsVerifyByteOrderAndGeographicIndexing() {
        val map=MagneticMap.bundled()
        // Two independently published examples on the NASA data-description page.
        assertEquals(-25.420,map.sample(-54.5,188.5)!!,.001)
        assertEquals(.163,map.sample(45.5,159.5)!!,.001)
        assertNull(map.sample(89.5,0.5))
        assertEquals(map.sample(-54.5,188.5),map.sample(-54.5,-171.5))
    }
    @Test fun illuminationAndProjectedAreasHavePhysicalBounds() {
        val map=MagneticMap.bundled();val g=(MarsScience().geometry(Instant.parse("2026-12-23T20:00:00Z")) as Calculation.Available).value
        val day=ReferenceRegion.visibility(0.0,180.0,0.0,180.0)
        val night=ReferenceRegion.visibility(0.0,180.0,0.0,0.0)
        assertEquals(0.0,day.visibleNightFraction,0.0);assertEquals(0.0,day.nightDiskFraction,0.0)
        assertEquals(night.facingFraction,night.visibleNightFraction,1e-12)
        assertTrue(night.facingFraction in 0.0..1.0);assertTrue(night.nightDiskFraction in 0.0..1.0)
        assertEquals(522,map.cells.size);assertTrue(map.cells.all{it.areaWeight>0&&it.areaWeight<=1})
    }
}
