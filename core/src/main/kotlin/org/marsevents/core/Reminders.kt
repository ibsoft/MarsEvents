package org.marsevents.core
import java.time.*

data class ObservingReminder(val id:String,val title:String,val event:Instant,val due:Instant,val site:Site?,val leadMinutes:Int,
 val onlyVisible:Boolean,val minAltitude:Double,val maxSun:Double,val quietStart:Int?,val quietEnd:Int?,val state:String="scheduled") {
 init {
  require(id.matches(Regex("[A-Za-z0-9_-]{1,80}"))&&title.isNotBlank()&&title.length<=200)
  require(leadMinutes in 0..10080&&minAltitude.isFinite()&&minAltitude in 0.0..90.0&&maxSun.isFinite()&&maxSun in -18.0..0.0)
  require((quietStart==null)==(quietEnd==null));require(quietStart==null||quietStart in 0..23);require(quietEnd==null||quietEnd in 0..23)
  require(state in setOf("scheduled","delivered","dismissed","expired","suppressed","permission denied"))
 }
}
object ReminderRules {
 fun quiet(instant:Instant,zone:ZoneId,start:Int?,end:Int?):Boolean {
  if(start==null||end==null||start==end)return false
  val hour=instant.atZone(zone).hour
  return if(start<end)hour>=start&&hour<end else hour>=start||hour<end
 }
 fun observable(reminder:ObservingReminder,ephemeris:Ephemeris=AstronomyEngine()):Boolean {
  if(!reminder.onlyVisible)return true
  val site=reminder.site ?: return false
  val mars=(ephemeris.position(Target.MARS,reminder.event,site) as? Calculation.Available)?.value ?: return false
  val sun=(ephemeris.position(Target.SUN,reminder.event,site) as? Calculation.Available)?.value ?: return false
  return mars.altitude>=maxOf(reminder.minAltitude,site.horizon)&&sun.altitude<=reminder.maxSun
 }
 fun mayDeliver(r:ObservingReminder,now:Instant)=r.state=="scheduled"&&now>=r.due&&now<=r.event.plusSeconds(3600)&&!quiet(now,r.site?.zone ?: ZoneOffset.UTC,r.quietStart,r.quietEnd)
}
