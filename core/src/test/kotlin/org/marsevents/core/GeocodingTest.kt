package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
class GeocodingTest {
 private fun fixture()=javaClass.getResourceAsStream("/geocoding-athens-2026-12-24.json")!!.bufferedReader().use{it.readText()}
 @Test fun liveFixtureHasVerifiedAthensZoneAndBoundedCoordinates() {
  val cities=GeocodingContract.decode(fixture());assertEquals(8,cities.size)
  assertTrue(cities.any{it.country=="GR"&&it.zoneId=="Europe/Athens"&&it.latitude in 37.0..39.0})
  assertTrue(GeocodingContract.decode("{}").isEmpty())
  assertThrows(Exception::class.java){GeocodingContract.decode(fixture().replace("Europe/Athens","Invalid/Zone"))}
  assertTrue(GeocodingContract.url("Athens&countryCode=US").contains("Athens%26countryCode%3DUS"))
 }
 @Test fun actualClientHandlesReplayAndFailureInjection() {
  val base=System.getenv("MARSEVENTS_GEOCODING_SIM");assumeTrue("Start geocoding simulation",base!=null)
  fun get(path:String,timeout:Int=2000)=PublicFeedClient(timeout).fetch(GeocodingContract.url("Athens","en","$base/$path"))
  assertEquals(8,GeocodingContract.decode((get("good") as PublicFeedResult.Success).text).size)
  assertTrue(GeocodingContract.decode((get("empty") as PublicFeedResult.Success).text).isEmpty())
  assertThrows(Exception::class.java){GeocodingContract.decode((get("invalid") as PublicFeedResult.Success).text)}
  assertEquals(PublicFeedResult.InvalidData,get("oversize"))
  assertEquals(PublicFeedResult.HttpError(429,120),get("rate"));assertEquals(PublicFeedResult.HttpError(503,null),get("error"))
  assertEquals(PublicFeedResult.HttpError(302,null),get("redirect"));assertEquals(PublicFeedResult.Timeout,get("slow",250))
 }
}
