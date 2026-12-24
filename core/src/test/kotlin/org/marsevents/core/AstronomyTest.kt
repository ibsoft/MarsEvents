package org.marsevents.core

import org.junit.Test
import org.junit.Assert.*
import java.time.*
import kotlin.math.abs

class AstronomyTest {
    private val engine = AstronomyEngine()
    private val athens = Site("test", "Synthetic test site", 37.9838, 23.7275, 100.0, "Europe/Athens")
    @Test fun independentHorizonsAirlessPositions() {
        val csv = checkNotNull(javaClass.getResourceAsStream("/horizons.csv")).bufferedReader().readLines()
        var maximum=0.0
        for(row in csv.drop(1).filter{it.isNotBlank()}) {
            val c=row.split(',')
            val site=Site(c[0],c[0],c[1].toDouble(),c[2].toDouble(),c[3].toDouble(),c[4])
            val t=Instant.parse(c[5]);val target=Target.valueOf(c[6])
            val actual=(engine.position(target,t,site) as Calculation.Available).value
            val reference=actual.copy(azimuth=c[7].toDouble(),altitude=c[8].toDouble())
            val error=angularSeparation(actual,reference)*60.0
            maximum=maxOf(maximum,error)
            println("HORIZONS ${c[0]} $target: separation=$error arcmin; altitude error=${abs(actual.altitude-reference.altitude)*60} arcmin")
            assertTrue("${c[0]} $target: $error arcmin exceeds predeclared 1 arcminute",error<=1.0)
        }
        assertEquals(8,csv.size-1)
        println("HORIZONS sample count=8 maximum=$maximum arcmin")
    }
    @Test fun rejectsInvalidSites() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY,91.0,-91.0).forEach { v ->
            assertThrows(IllegalArgumentException::class.java){athens.copy(latitude=v)}
        }
        assertThrows(IllegalArgumentException::class.java){athens.copy(longitude=181.0)}
        assertThrows(IllegalArgumentException::class.java){athens.copy(elevation=Double.NaN)}
        assertThrows(IllegalArgumentException::class.java){athens.copy(horizon=-1.0)}
        assertThrows(IllegalArgumentException::class.java){athens.copy(zoneId="Not/AZone")}
        assertThrows(IllegalArgumentException::class.java){athens.copy(name=" ")}
    }
    @Test fun dateLineWrapIsEquivalent() {
        val t=Instant.parse("2025-01-15T20:00:00Z")
        val a=(engine.position(Target.MARS,t,athens.copy(longitude=180.0)) as Calculation.Available).value
        val b=(engine.position(Target.MARS,t,athens.copy(longitude=-180.0)) as Calculation.Available).value
        assertEquals(a.altitude,b.altitude,1e-8);assertEquals(a.azimuth,b.azimuth,1e-8)
    }
    @Test fun dstNightHasRealElapsedLength() {
        val spring=(engine.night(LocalDate.parse("2025-03-29"),Target.MARS,athens) as Calculation.Available).value
        val autumn=(engine.night(LocalDate.parse("2025-10-25"),Target.MARS,athens) as Calculation.Available).value
        assertEquals(23,Duration.between(spring.start,spring.end).toHours().toInt())
        assertEquals(25,Duration.between(autumn.start,autumn.end).toHours().toInt())
        for(n in listOf(spring,autumn)) {
            assertTrue(n.crossings.all{it.instant>=n.start && it.instant<n.end})
            assertEquals(n.crossings.sortedBy{it.instant},n.crossings)
        }
    }
    @Test fun ambiguousAndNonexistentLocalTimesRequireExplicitResolution() {
        val zone=ZoneId.of("Europe/Athens")
        assertThrows(IllegalArgumentException::class.java){resolveLocal(LocalDateTime.parse("2025-03-30T03:30"),zone)}
        val local=LocalDateTime.parse("2025-10-26T03:30")
        assertThrows(IllegalArgumentException::class.java){resolveLocal(local,zone)}
        val a=resolveLocal(local,zone,ZoneOffset.ofHours(3));val b=resolveLocal(local,zone,ZoneOffset.ofHours(2))
        assertEquals(3600L,Duration.between(a,b).seconds)
    }
    @Test fun polarDayDoesNotInventSunrise() {
        val n=(engine.night(LocalDate.parse("2025-06-21"),Target.MARS,
            Site("pole","Synthetic polar case",89.0,0.0,0.0,"UTC")) as Calculation.Available).value
        assertTrue(n.crossings.none{it.kind in listOf(Crossing.Kind.SUNRISE,Crossing.Kind.SUNSET,Crossing.Kind.ASTRO_DUSK,Crossing.Kind.ASTRO_DAWN)})
    }
    @Test fun timeConversionAndCoverage() {
        listOf("2000-01-01T00:00:00Z","2025-06-21T12:34:56.123Z","2050-12-31T23:59:59Z").forEach {
            val t=Instant.parse(it);assertEquals(t,t.toAstroTime().toInstant())
        }
        assertEquals(Calculation.OutOfCoverage,engine.position(Target.MARS,Instant.parse("1999-12-31T23:59:59Z"),athens))
        assertEquals(Calculation.OutOfCoverage,engine.position(Target.MARS,AstronomyEngine.last,athens))
    }
    @Test fun nightCrossingsSatisfyDocumentedAltitudeThreshold() {
        val n=(engine.night(LocalDate.parse("2025-01-15"),Target.MARS,athens) as Calculation.Available).value
        for(e in n.crossings) {
            val angle=when(e.kind){
                Crossing.Kind.CIVIL_DUSK,Crossing.Kind.CIVIL_DAWN->-6.0
                Crossing.Kind.NAUTICAL_DUSK,Crossing.Kind.NAUTICAL_DAWN->-12.0
                Crossing.Kind.ASTRO_DUSK,Crossing.Kind.ASTRO_DAWN->-18.0
                else->continue
            }
            val p=(engine.position(Target.SUN,e.instant,athens) as Calculation.Available).value
            assertEquals(angle,p.altitude,0.001)
        }
    }
}
