package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import java.time.Instant
class RoverPositionTest {
 private val now=Instant.parse("2026-12-24T00:00:00Z")
 private fun fixture()=javaClass.getResourceAsStream("/nasa-M20_waypoints_current.json")!!.bufferedReader().use{it.readText()}
 @Test fun officialReportedPositionAndSol(){val p=RoverPositions.decode(fixture(),now);assertEquals(2072,p.sol);assertEquals(18.43556365,p.latitude,1e-8);assertEquals(77.23274418,p.longitude,1e-8);assertEquals(now,p.received)}
 @Test fun rejectsMalformedAndOutOfRange(){for(s in listOf("{}",fixture().replace("2072","2072.5"),fixture().replace("18.43556365","999"),fixture()+"{}","x".repeat(262145))){assertThrows(Exception::class.java){RoverPositions.decode(s,now)}}}
 @Test fun actualHttpFailuresRetainCallerControl(){val base=System.getenv("MARSEVENTS_ROVER_SIM");assumeTrue("Start rover simulation",base!=null);fun get(p:String,t:Int=2000)=PublicFeedClient(t).fetch("$base/$p")
  assertEquals(2072,RoverPositions.decode((get("good") as PublicFeedResult.Success).text,now).sol)
  assertThrows(Exception::class.java){RoverPositions.decode((get("invalid") as PublicFeedResult.Success).text,now)}
  assertEquals(PublicFeedResult.HttpError(429,120),get("rate"));assertEquals(PublicFeedResult.HttpError(503,null),get("error"));assertEquals(PublicFeedResult.HttpError(302,null),get("redirect"));assertEquals(PublicFeedResult.Timeout,get("slow",250));assertEquals(PublicFeedResult.InvalidData,get("oversize"))
 }
}
