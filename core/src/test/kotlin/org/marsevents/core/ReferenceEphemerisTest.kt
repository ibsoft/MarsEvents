package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class ReferenceEphemerisTest {
 @Test fun publishedSamplesAndHalfStepInterpolationMatch() {
  val rows=checkNotNull(javaClass.getResourceAsStream("/reference-geometry-checkpoints.csv")).bufferedReader().use{it.readLines().drop(1)}
  rows.forEach {line->val v=line.split(',').map(String::toDouble);val time=Instant.ofEpochMilli(v[0].toLong());val g=checkNotNull(ReferenceEphemeris.geometry(time))
   assertEquals(v[1],g.centralMeridianWest,1e-10);assertEquals(v[2],g.diameterArcsec,1e-12);assertEquals(v[3],g.illuminatedFraction,1e-12);assertEquals(v[4],g.poleAngle,1e-10);assertEquals(v[5],g.subObserverLatitude,1e-12);assertEquals(v[6],g.subSolarLatitude,1e-12);assertEquals(v[7],g.solarLongitude,1e-10)
   assertEquals(1.0,g.surface(g.subObserverLatitude,g.centralMeridianWest).z,1e-12)
   for(vector in listOf(g.primeInView,g.eastInView,g.poleInView,g.sunInView))assertEquals(1.0,vector.dot(vector),1e-12)
   assertEquals(g,(MarsScience().geometry(time) as Calculation.Available).value)
  }
  assertNull(ReferenceEphemeris.geometry(ReferenceEphemeris.first.minusMillis(1)))
  assertNull(ReferenceEphemeris.geometry(ReferenceEphemeris.last.plusMillis(1)))
  assertNotNull(ReferenceEphemeris.geometry(ReferenceEphemeris.last))
 }
 @Test fun publishedTableAlsoAgreesWithIndependentHorizonsWithinRecordedTolerances() {
  val rows=checkNotNull(javaClass.getResourceAsStream("/reference-season-horizons.csv")).bufferedReader().use{it.readLines().drop(1)}
  var covered=0
  rows.forEach {line->val c=line.split(',');val g=ReferenceEphemeris.geometry(Instant.parse(c[0])) ?: return@forEach;covered++
   assertTrue(circularDifference(g.centralMeridianWest,c[3].toDouble())<=.5)
   assertEquals(c[4].toDouble(),g.subObserverLatitude,.5)
   assertEquals(c[6].toDouble(),g.subSolarLatitude,.02)
   assertEquals(c[2].toDouble(),g.diameterArcsec,.015)
   assertEquals(c[1].toDouble()/100,g.illuminatedFraction,.001)
  };assertEquals(4,covered)
 }
}
