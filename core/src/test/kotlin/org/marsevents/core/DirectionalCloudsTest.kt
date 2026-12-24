package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class DirectionalCloudsTest {
    private val site=Site("fixture","Synthetic equator",0.0,0.0,0.0,"UTC",0.0)
    @Test fun destinationsRespectBearingRangeAndHorizon() {
        assertTrue(DirectionalClouds.points(site,2.9,0.0).isEmpty())
        val north=DirectionalClouds.points(site,45.0,0.0)
        val east=DirectionalClouds.points(site,45.0,90.0)
        assertEquals(3,north.size)
        for(i in north.indices){assertEquals(north[i].layerKm,north[i].distanceKm,1e-10);assertEquals(0.0,north[i].longitude,1e-10);assertEquals(0.0,east[i].latitude,1e-10);assertEquals(north[i].latitude,east[i].longitude,1e-10)}
        assertTrue(DirectionalClouds.points(site,3.0,0.0).all{it.distanceKm<=90})
        assertTrue(DirectionalClouds.points(site,90.0,25.0).all{it.distanceKm<1e-10})
        assertTrue(DirectionalClouds.points(site.copy(longitude=179.99),10.0,90.0).all{it.longitude in -180.0..180.0})
    }
}
