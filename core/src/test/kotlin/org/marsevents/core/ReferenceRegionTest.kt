package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class ReferenceRegionTest {
    @Test fun exactAreaSelectionMatchesIndependentReferenceEquations() {
        val rows=checkNotNull(javaClass.getResourceAsStream("/reference-magnetic-visibility.csv")).bufferedReader().use{it.readLines().drop(1)}
        rows.forEach {line->val v=line.split(',').map(String::toDouble);val m=ReferenceRegion.visibility(v[0],v[1],v[2],v[3])
            assertEquals(v[4],m.facingFraction,1e-12);assertEquals(v[5],m.visibleNightFraction,1e-12);assertEquals(v[6],m.nightDiskFraction,1e-12)
        }
        assertEquals(522,ReferenceRegion.cells.size)
        assertEquals(0,ReferenceRegion.classification(89.5,0.0))
        for(lat in -85..0 step 5)for(lon in 0..355 step 5)assertEquals(ReferenceRegion.classification(lat.toDouble(),lon.toDouble()),ReferenceRegion.classification(lat.toDouble(),lon+360.0))
    }
    @Test fun referenceGapsMergeBeforeTwentyMinuteMinimum() {
        val t=Instant.parse("2026-12-24T00:00:00Z");val times=(0..20).map{t.plusSeconds(it*300L)}
        val merged=ReferenceIntervals.fromSamples(times,times.indices.map{it in 0..1||it in 5..7})
        assertEquals(listOf(FeatureInterval(t,t.plusSeconds(2400))),merged)
        val separate=ReferenceIntervals.fromSamples(times,times.indices.map{it in 0..3||it in 11..14})
        assertEquals(2,separate.size)
        assertTrue(ReferenceIntervals.fromSamples(times,times.indices.map{it==0}).isEmpty())
    }
}
