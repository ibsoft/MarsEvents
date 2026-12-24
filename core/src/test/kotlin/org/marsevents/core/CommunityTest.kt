package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class CommunityTest {
 @Test fun syntheticLocationsGroupByDistanceAndNameWithoutCountingPeople() {
  val data="""{"sites":[[0,0,"Synthetic Town","XX",2,"2026-12-20"],[0,0.05,"Synthetic Town","XX",3,"2026-12-24"],[0,0.06,"Different Town","XX",1,null]],"total":6,"visits":{"all":10}}"""
  val snapshot=CommunityContract.sites(data);assertEquals(3,snapshot.sites.size);val groups=snapshot.grouped();assertEquals(2,groups.size);assertEquals("2026-12-24",groups.first().lastVisit.toString());assertTrue(snapshot.csv().contains("submissions_not_people"))
  assertThrows(Exception::class.java){CommunityContract.sites(data.replace("[0,0,","[91,0,"))}
 }
 @Test fun visitCountsAggregateByDateAndPreserveUnknownCountry() {
  val visits=CommunityContract.visits("""{"days":[["2026-12-23","XX",2],["2026-12-23","GR",3],["2026-12-24","GR",4]],"since":"2026-12-11"}""")
  assertEquals(listOf(5L,4L),visits.daily().values.toList());assertTrue(visits.csv().contains("2026-12-23,\"XX\",2"))
  assertThrows(Exception::class.java){CommunityContract.visits("""{"days":[["2026-12-23","XX",-1]]}""")}
 }
}
