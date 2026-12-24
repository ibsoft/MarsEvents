package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class MoonOverlayTest {
 @Test fun cylindricalShadowHasCorrectSideAndRadius() {
  val science=MoonScience.bundled();val sun=Vec3(1.0,0.0,0.0)
  assertTrue(science.inCylindricalShadow(Vec3(-9000.0,0.0,0.0),sun))
  assertFalse(science.inCylindricalShadow(Vec3(9000.0,0.0,0.0),sun))
  assertFalse(science.inCylindricalShadow(Vec3(-9000.0,3400.0,0.0),sun))
  assertTrue(science.inCylindricalShadow(Vec3(-9000.0,3380.0,0.0),sun))
 }
 @Test fun orbitOverviewContainsCurrentPositionsAndHonoursCoverage() {
  val science=MoonScience.bundled();val time=Instant.parse("2026-12-24T20:00:00Z")
  val tracks=science.tracks(time);val positions=checkNotNull(science.positions(time))
  assertEquals(2,tracks.size)
  positions.forEach {p->val track=checkNotNull(tracks[p.moon]);assertEquals(61,track.size)
   assertEquals(p.westArcsec,track[30].first,.02);assertEquals(p.northArcsec,track[30].second,.02)
   assertTrue(track.all{it.first.isFinite()&&it.second.isFinite()})}
  assertTrue(science.tracks(Instant.parse("2025-01-01T00:00:00Z")).isEmpty())
 }
}
