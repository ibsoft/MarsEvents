package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant

class MarsTest {
    @Test fun independentHorizonsGeometry() {
        val rows=checkNotNull(javaClass.getResourceAsStream("/mars-geometry.csv")).bufferedReader().readLines().drop(1)
        assertEquals(4,rows.size)
        for(row in rows) {
            val c=row.split(',');val g=(MarsScience(preferReference=false).geometry(Instant.parse(c[0])) as Calculation.Available).value
            val cmError=circularDifference(g.centralMeridianWest,c[3].toDouble())
            val paError=circularDifference(g.poleAngle,c[7].toDouble())
            println("MARS ${c[0]} CM=${g.centralMeridianWest} error=$cmError deg; pole=${g.poleAngle} error=$paError deg; diameter=${g.diameterArcsec}; phase=${g.illuminatedFraction}; latitude=${g.subObserverLatitude}")
            assertTrue("central meridian $cmError",cmError<=0.5)
            assertTrue("pole angle $paError",paError<=0.5)
            assertEquals(c[4].toDouble(),g.subObserverLatitude,0.5)
            assertEquals("subsolar latitude",c[6].toDouble(),g.subSolarLatitude,0.01)
            assertEquals(c[2].toDouble(),g.diameterArcsec,0.01)
            assertEquals(c[1].toDouble()/100,g.illuminatedFraction,0.001)
            assertEquals(c[11].toDouble(),g.phaseAngle,0.1)
        }
    }
    @Test fun sphereBasisRemainsOrthonormalAndProjectedCentreFacesEarth() {
        val g=(MarsScience().geometry(Instant.parse("2025-01-15T20:00:00Z")) as Calculation.Available).value
        for(v in listOf(g.primeInView,g.eastInView,g.poleInView,g.sunInView)) assertEquals(1.0,v.dot(v),1e-10)
        assertEquals(0.0,g.primeInView.dot(g.poleInView),1e-10)
        assertTrue(g.surface(g.subObserverLatitude,g.centralMeridianWest).z>0.999)
        assertTrue(g.surface(-g.subObserverLatitude,wrapDegrees(g.centralMeridianWest+180)).z< -0.999)
    }
    @Test fun missingDataAndLargeGapsNeverCertifyAWindow() {
        val t=Instant.parse("2025-01-01T00:00:00Z")
        val samples=listOf(SkySample(t,30.0,-12.0),SkySample(t.plusSeconds(300),35.0,-12.0),
            SkySample(t.plusSeconds(600),null,-12.0),SkySample(t.plusSeconds(900),40.0,-12.0),
            SkySample(t.plusSeconds(1200),41.0,-12.0),SkySample(t.plusSeconds(3600),42.0,-12.0))
        val w=MarsScience().windows(samples,25.0,-6.0)
        assertEquals(2,w.size);assertEquals(t.plusSeconds(300),w[0].end)
        assertEquals(t.plusSeconds(900),w[1].start);assertEquals(t.plusSeconds(1200),w[1].end)
        assertTrue(MarsScience().windows(samples,60.0,-6.0).isEmpty())
    }
}
