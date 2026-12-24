package org.marsevents.core
import com.google.gson.JsonParser
import java.time.Instant
object ReferenceSeasonEvents {
 val raw:String by lazy {checkNotNull(javaClass.getResourceAsStream("/ephemerides/reference-season-events.json")).bufferedReader().use{it.readText()}}
 val events:List<SeasonEvent> by lazy {JsonParser.parseString(raw).asJsonArray.map {v->val o=v.asJsonObject
  SeasonEvent(Instant.ofEpochMilli(o["epochMillis"].asLong),SeasonEvent.Kind.valueOf(o["kind"].asString),o["solarLongitude"].takeUnless{it.isJsonNull}?.asDouble,"Planetary Events · published season key date",o["description"].asString)
 }.sortedBy{it.instant}}
}
