package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
import kotlin.math.*
class HeightGuidesTest {
    @Test fun drawingExaggerationDoesNotChangePhysicalIllumination() {
        val g=(MarsScience().geometry(Instant.parse("2026-12-23T20:00:00Z")) as Calculation.Available).value
        val normal=HeightGuides.at(g,1.0);val large=HeightGuides.at(g,4.0)
        normal.zip(large).forEach{(a,b)->
            assertEquals(a.points.map{it==null},b.points.map{it==null})
            b.points.filterNotNull().forEach{assertEquals(1+b.heightKm/3396.19*4,sqrt(it.dot(it)),1e-12)}
        }
        val full=HeightGuides.at(g.copy(sunInView=Vec3(0.0,0.0,1.0)),4.0)
        assertTrue(full.all{it.points.all{p->p==null}})
        val half=HeightGuides.at(g.copy(sunInView=Vec3(1.0,0.0,0.0)),4.0)
        assertEquals(listOf(90,150),half.map{it.heightKm})
        assertTrue(half.all{it.points.filterNotNull().all{p->p.x<0}})
        assertEquals(.9f,half.first().opacity[180],1e-6f)
        assertThrows(IllegalArgumentException::class.java){HeightGuides.at(g,0.0)}
    }
}
