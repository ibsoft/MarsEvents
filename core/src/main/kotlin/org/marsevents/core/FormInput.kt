package org.marsevents.core

import java.time.*

data class InputIssue(val code:Code,val args:List<String> = emptyList()) {
 enum class Code { REQUIRED, NUMBER, INTEGER, RANGE, LENGTH, ZONE, DATE, YEARS, UTC_TIME, LOCAL_TIME, COVERAGE, FUTURE, DST_GAP, DST_OVERLAP, ORDER, SPAN, REMINDER_PAST }
}
object FormInput {
 private fun issue(code:InputIssue.Code,vararg args:Any)=InputIssue(code,args.map{it.toString()})
 fun text(value:String,max:Int,required:Boolean=false):InputIssue? = when {
  required&&value.isBlank()->issue(InputIssue.Code.REQUIRED)
  value.length>max->issue(InputIssue.Code.LENGTH,max,value.length)
  else->null
 }
 fun number(value:String)=value.trim().replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}
 fun decimal(value:String,min:Double,max:Double,optional:Boolean=false):InputIssue? {
  if(value.isBlank())return if(optional)null else issue(InputIssue.Code.REQUIRED)
  val v=number(value)?:return issue(InputIssue.Code.NUMBER)
  fun display(n:Double)=if(n==n.toLong().toDouble())n.toLong().toString() else n.toString()
  return if(v in min..max)null else issue(InputIssue.Code.RANGE,display(min),display(max))
 }
 fun integer(value:String,min:Int,max:Int):InputIssue? {
  if(value.isBlank())return issue(InputIssue.Code.REQUIRED)
  val v=value.trim().toIntOrNull()?:return issue(InputIssue.Code.INTEGER)
  return if(v in min..max)null else issue(InputIssue.Code.RANGE,min,max)
 }
 fun zone(value:String):InputIssue? = if(value.trim() in ZoneId.getAvailableZoneIds())null else issue(if(value.isBlank())InputIssue.Code.REQUIRED else InputIssue.Code.ZONE)
 fun date(value:String,firstYear:Int?=null,lastYear:Int?=null):InputIssue? {
  if(value.isBlank())return issue(InputIssue.Code.REQUIRED)
  val d=runCatching{LocalDate.parse(value.trim())}.getOrNull()?:return issue(InputIssue.Code.DATE)
  return if(firstYear!=null&&lastYear!=null&&d.year !in firstYear..lastYear)issue(InputIssue.Code.YEARS,firstYear,lastYear)else null
 }
 fun rangeEnd(from:String,to:String,maxDays:Long):InputIssue? {
  date(to)?.let{return it};if(date(from)!=null)return null
  val a=LocalDate.parse(from.trim());val b=LocalDate.parse(to.trim())
  return when { b<a->issue(InputIssue.Code.ORDER); java.time.temporal.ChronoUnit.DAYS.between(a,b)>maxDays->issue(InputIssue.Code.SPAN,maxDays);else->null }
 }
 fun instant(value:String,first:Instant,last:Instant,future:Boolean=false,now:Instant=Instant.now()):InputIssue? {
  if(value.isBlank())return issue(InputIssue.Code.REQUIRED)
  val t=runCatching{Instant.parse(value.trim())}.getOrNull()?:return issue(InputIssue.Code.UTC_TIME)
  return when {t<first||t>=last->issue(InputIssue.Code.COVERAGE,first.atOffset(ZoneOffset.UTC).year,last.minusNanos(1).atOffset(ZoneOffset.UTC).year);future&&t<=now->issue(InputIssue.Code.FUTURE);else->null}
 }
 fun localTime(value:String,zone:ZoneId,offset:String,first:Instant,last:Instant):InputIssue? {
  if(value.isBlank())return issue(InputIssue.Code.REQUIRED)
  val t=runCatching{LocalDateTime.parse(value.trim())}.getOrNull()?:return issue(InputIssue.Code.LOCAL_TIME)
  val offsets=zone.rules.getValidOffsets(t)
  if(offsets.isEmpty())return issue(InputIssue.Code.DST_GAP)
  if(offsets.size>1&&offsets.none{it.id==offset})return issue(InputIssue.Code.DST_OVERLAP)
  return instant(t.toInstant(offsets.find{it.id==offset}?:offsets.first()).toString(),first,last)
 }
 fun equipment(values:Map<String,String>):Map<String,InputIssue> = buildMap {
  fun add(k:String,v:InputIssue?){if(v!=null)put(k,v)}
  add("name",text(values["name"].orEmpty().trim(),120,true));add("type",text(values["type"].orEmpty(),120));add("mount",text(values["mount"].orEmpty(),120))
  for((key,bounds) in linkedMapOf("aperture" to (1.0 to 10000.0),"focal" to (1.0 to 100000.0),"factor" to (.05 to 20.0),"obstruction" to (0.0 to 99.0),"eyepiece" to (.1 to 200.0),"apparent" to (1.0 to 180.0),"stop" to (.1 to 200.0),"width" to (.1 to 200.0),"height" to (.1 to 200.0),"pixel" to (.1 to 100.0),"rotation" to (-360.0 to 360.0)))add(key,decimal(values[key].orEmpty(),bounds.first,bounds.second,key=="stop"))
  add("bin",integer(values["bin"].orEmpty(),1,16))
 }
}
