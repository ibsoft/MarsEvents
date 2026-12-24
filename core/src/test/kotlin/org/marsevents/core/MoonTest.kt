package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
import kotlin.math.*
class MoonTest {
    private fun table(moon:Int)=MoonTable(checkNotNull(javaClass.getResourceAsStream("/ephemerides/$moon.bin")))
    private fun rows(moon:Int,centre:Int)=checkNotNull(javaClass.getResourceAsStream("/moons/fixture-$moon-$centre.csv")).bufferedReader().use{it.readLines().drop(1).map{line->line.split(',').map(String::trim)}}
    @Test fun offGridJplStatesAndApparentSeparation() {
        val science=MoonScience.bundled()
        for(moon in listOf(401,402)) {
            val table=table(moon)
            for(r in rows(moon,499)) {
                val actual=checkNotNull(table.position(r[1].toDouble()-2451545));val expected=Vec3(r[2].toDouble(),r[3].toDouble(),r[4].toDouble())
                val error=sqrt((actual-expected).dot(actual-expected));println("Moon $moon off-grid position error km=$error")
                assertTrue("Hermite interpolation error $error km",error<0.06)
            }
            for((moonRow,marsRow) in rows(moon,399).zip(rows(499,399))) {
                fun vector(r:List<String>)=Vec3(r[2].toDouble(),r[3].toDouble(),r[4].toDouble())
                val m=vector(moonRow).unit();val p=vector(marsRow).unit();val cross=m.cross(p)
                val expected=atan2(sqrt(cross.dot(cross)),m.dot(p))*206264.80624709636
                val actual=checkNotNull(science.positions(Instant.parse(moonRow[0]))).first{it.moon.code==moon}.separationArcsec
                println("Moon $moon apparent separation error arcsec=${abs(actual-expected)}")
                assertEquals(expected,actual,0.05)
            }
        }
        assertNull(science.positions(Instant.parse("2025-01-15T20:00:00Z")))
    }
    @Test fun independentHorizonsPeakTimes() {
        // Independent geocentric LT+S vectors sampled every 30 s; quadratic peak interpolation.
        // Raw replies, requests and analysis: docs/benchmarks/moon-peaks/.
        val start=Instant.parse("2026-12-23T12:00:00Z")
        val events=checkNotNull(MoonScience.bundled().elongations(start,start.plusSeconds(86400)))
        for((code,expected) in listOf(401 to "2026-12-23T13:00:13.162082Z",402 to "2026-12-23T16:03:06.517283Z")) {
            val event=events.first{it.position.moon.code==code}
            assertTrue("Independent peak differs by more than 2 seconds",abs(Duration.between(Instant.parse(expected),event.position.instant).toMillis())<=2000)
        }
    }
    @Test fun elongationsAreLocalMaximaWithNoDuplicateEvents() {
        val science=MoonScience.bundled();val start=Instant.parse("2026-12-23T12:00:00Z")
        val peaks=checkNotNull(science.elongations(start,start.plusSeconds(86400)))
        assertTrue(peaks.size in 6..10)
        for(event in peaks) {
            val p=event.position
            for(delta in listOf(-120L,120L))assertTrue(checkNotNull(science.positions(p.instant.plusSeconds(delta))).first{it.moon==p.moon}.separationArcsec<p.separationArcsec)
            println("Elongation ${p.moon} ${p.instant} ${p.separationArcsec}")
        }
        assertEquals(peaks.size,peaks.map{it.position.moon to it.position.instant}.distinct().size)
    }
}
