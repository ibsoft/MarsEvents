package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*

class SurfaceFeaturesTest {
    @Test fun opposingFeatureIsHiddenAndSolarCriterionUsesActualNormal() {
        val g=(MarsScience().geometry(Instant.parse("2025-01-15T20:00:00Z")) as Calculation.Available).value
        val front=MarsFeature(0,"Synthetic test centre",g.subObserverLatitude,g.centralMeridianWest)
        val back=front.copy(latitude=-front.latitude,longitudeWest=wrapDegrees(front.longitudeWest+180))
        assertTrue(SurfaceFeatures.view(g,front).centreAngle<0.4)
        assertTrue(SurfaceFeatures.view(g,back).centreAngle>179.6)
        assertFalse(SurfaceFeatures.view(g,back).visible)
        assertFalse(SurfaceFeatures.view(g.copy(sunInView=Vec3(0.0,0.0,-1.0)),front).visible)
    }
    @Test fun equatorialTerminatorsHaveZeroSolarAltitude() {
        for(date in listOf("2025-01-15T20:00:00Z","2026-12-23T12:00:00Z","2027-06-01T00:00:00Z")) {
            val g=(MarsScience().geometry(Instant.parse(date)) as Calculation.Available).value
            for(lon in listOf(g.morningEquatorialTerminatorWest,g.eveningEquatorialTerminatorWest))
                assertEquals(0.0,g.surface(0.0,lon).dot(g.sunInView),1e-12)
            assertTrue(g.surface(0.0,g.subSolarLongitudeWest).dot(g.sunInView)>0.8)
        }
    }
    @Test fun windowsRespectHolesAndTransitsCrossTheMeridian() {
        val t=Instant.parse("2025-01-15T00:00:00Z")
        val samples=(0..300).map {i->SkySample(t.plusSeconds(i*300L),if(i in 70..90)null else 45.0,-12.0)}
        val result=SurfaceFeatures.night(samples,25.0,-6.0)
        assertEquals(5,result.size)
        for(n in result) {
            assertTrue(n.transits.isNotEmpty())
            for(transit in n.transits) {
                val g=(MarsScience().geometry(transit) as Calculation.Available).value
                assertTrue(circularDifference(g.centralMeridianWest,n.feature.longitudeWest)<0.05)
            }
            for(w in n.intervals) {
                assertFalse(w.start<t.plusSeconds(70*300)&&w.end>t.plusSeconds(90*300))
                for(s in samples.filter{it.instant>=w.start&&it.instant<=w.end}) {
                    assertNotNull(s.marsAltitude)
                    val g=(MarsScience().geometry(s.instant) as Calculation.Available).value
                    assertTrue(SurfaceFeatures.view(g,n.feature).visible)
                }
            }
        }
        assertTrue(SurfaceFeatures.night(samples,80.0,-6.0).all{it.intervals.isEmpty()})
    }
}
