package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.*
class FormInputTest {
 private val first=Instant.parse("2000-01-01T00:00:00Z")
 private val last=Instant.parse("2051-01-01T00:00:00Z")
 @Test fun numbersAreFiniteAndExplainTheirLimits() {
  for(v in listOf("NaN","Infinity","1e999","abc","1.2.3"))assertEquals(InputIssue.Code.NUMBER,FormInput.decimal(v,1.0,100.0)?.code)
  assertEquals(InputIssue.Code.REQUIRED,FormInput.decimal(" ",1.0,100.0)?.code)
  assertNull(FormInput.decimal(" 12,5 ",1.0,100.0));assertEquals(12.5,FormInput.number("12,5")!!,0.0)
  assertEquals(listOf("1","100"),FormInput.decimal("101",1.0,100.0)?.args)
  assertEquals(InputIssue.Code.INTEGER,FormInput.integer("1.5",1,16)?.code)
  assertEquals(InputIssue.Code.RANGE,FormInput.integer("17",1,16)?.code)
  assertNull(FormInput.integer(" 16 ",1,16));assertNull(FormInput.decimal("",.1,200.0,true))
 }
 @Test fun equipmentReportsEveryBadFieldAndAcceptsCorrections() {
  val v=mutableMapOf("name" to "Rig","type" to "","mount" to "","aperture" to "200","focal" to "2000","factor" to "1","obstruction" to "0","eyepiece" to "10","apparent" to "50","stop" to "","width" to "12","height" to "8","pixel" to "4","rotation" to "0","bin" to "1")
  assertTrue(FormInput.equipment(v).isEmpty())
  v["name"]=" ";v["aperture"]="0";v["bin"]="1.5";v["pixel"]="NaN"
  assertEquals(setOf("name","aperture","bin","pixel"),FormInput.equipment(v).keys)
  v["name"]="Rig";v["aperture"]="200";v["bin"]="2";v["pixel"]="4,5"
  assertTrue(FormInput.equipment(v).isEmpty())
 }
 @Test fun textAndZonesGiveSpecificProblems() {
  assertEquals(InputIssue.Code.REQUIRED,FormInput.text(" ",100,true)?.code)
  assertEquals(listOf("3","4"),FormInput.text("abcd",3)?.args)
  assertNull(FormInput.text("",3));assertNull(FormInput.zone("Europe/Athens"));assertNull(FormInput.zone("UTC"))
  assertEquals(InputIssue.Code.ZONE,FormInput.zone("Athens")?.code)
 }
 @Test fun dateRangesAreStrictOrderedAndBounded() {
  assertEquals(InputIssue.Code.DATE,FormInput.date("2026-02-30")?.code)
  assertEquals(InputIssue.Code.YEARS,FormInput.date("2051-01-01",2000,2050)?.code)
  assertEquals(InputIssue.Code.ORDER,FormInput.rangeEnd("2026-02-02","2026-02-01",10)?.code)
  assertEquals(InputIssue.Code.SPAN,FormInput.rangeEnd("2026-02-01","2026-02-12",10)?.code)
  assertNull(FormInput.rangeEnd("2026-02-01","2026-02-11",10))
 }
 @Test fun utcCoverageAndFutureRulesHaveExactBoundaries() {
  assertNull(FormInput.instant(first.toString(),first,last))
  assertEquals(InputIssue.Code.COVERAGE,FormInput.instant(last.toString(),first,last)?.code)
  assertEquals(InputIssue.Code.UTC_TIME,FormInput.instant("2026-02-30T00:00:00Z",first,last)?.code)
  assertEquals(InputIssue.Code.FUTURE,FormInput.instant(first.toString(),first,last,true,first)?.code)
  assertNull(FormInput.instant(first.plusSeconds(1).toString(),first,last,true,first))
 }
 @Test fun localTimeRejectsClockChangeGapsAndRequiresOverlapChoice() {
  val zone=ZoneId.of("Europe/Athens")
  assertEquals(InputIssue.Code.DST_GAP,FormInput.localTime("2026-03-29T03:30",zone,"",first,last)?.code)
  assertEquals(InputIssue.Code.DST_OVERLAP,FormInput.localTime("2026-10-25T03:30",zone,"",first,last)?.code)
  for(offset in listOf("+02:00","+03:00"))assertNull(FormInput.localTime("2026-10-25T03:30",zone,offset,first,last))
 }
}
