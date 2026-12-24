package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
class CampaignHttpTest {
 @Test fun realClientHandlesReplayAndInjectedFailures() {
  val base=System.getenv("MARSEVENTS_CAMPAIGN_SIM");assumeTrue("Start campaign simulation",base!=null)
  fun get(path:String,timeout:Int=2000)=PublicFeedClient(timeout).fetch("$base/$path")
  val good=get("good") as PublicFeedResult.Success;assertEquals(28,CampaignContract.decode(good.text).days.size)
  val invalid=get("invalid") as PublicFeedResult.Success;assertThrows(Exception::class.java){CampaignContract.decode(invalid.text)}
  assertEquals(PublicFeedResult.InvalidData,get("oversize"))
  assertEquals(PublicFeedResult.HttpError(429,120),get("rate"))
  assertEquals(PublicFeedResult.HttpError(503,null),get("error"))
  assertEquals(PublicFeedResult.HttpError(302,null),get("redirect"))
  assertEquals(PublicFeedResult.Timeout,get("slow",250))
  assertEquals("synthetic-fixture",CampaignContract.alerts((get("alerts") as PublicFeedResult.Success).text).single().id)
 }
}
