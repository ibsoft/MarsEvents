package org.marsevents.core

import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID

object Exports {
    private val utc=DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    fun csvCell(value:String):String {
        val safe=if(value.trimStart().firstOrNull() in listOf('=','+','-','@')) "'"+value else value
        return "\""+safe.replace("\"","\"\"")+"\""
    }
    fun eventsCsv(events:List<Crossing>):String = buildString {
        append("event,utc,source,status\r\n")
        events.forEach {append(listOf(it.kind.name,it.instant.toString(),AstronomyEngine.source,"experimental").joinToString(",",transform=::csvCell));append("\r\n")}
    }
    fun positionsCsv(positions:List<Position>):String = buildString {
        append("target,utc,altitude_deg_airless,azimuth_deg_north_east,ra_hours_of_date,declination_deg_of_date,distance_au\r\n")
        positions.forEach {p->append(listOf(p.target.name,p.instant.toString(),p.altitude.toString(),p.azimuth.toString(),p.rightAscensionHours.toString(),p.declination.toString(),p.distanceAu.toString()).joinToString(","));append("\r\n")}
    }
    fun geometryCsv(g:MarsGeometry):String =
        "utc,diameter_arcsec,illuminated_fraction,phase_angle_deg,phase_defect_arcsec,cm_west_deg,subobserver_latitude_planetodetic_deg,pole_position_angle_deg,distance_au,solar_longitude_deg,subsolar_latitude_planetodetic_deg,visual_magnitude,heliocentric_distance_au,subsolar_longitude_west_deg,morning_equatorial_terminator_west_deg,evening_equatorial_terminator_west_deg,geometry_source,local_solar_time_hours,geocentric_ra_hours,geocentric_dec_deg\r\n"+
        listOf(g.instant,g.diameterArcsec,g.illuminatedFraction,g.phaseAngle,g.phaseDefectArcsec,g.centralMeridianWest,g.subObserverLatitude,g.poleAngle,g.distanceAu,g.solarLongitude,g.subSolarLatitude,g.magnitude,g.heliocentricDistanceAu,g.subSolarLongitudeWest,g.morningEquatorialTerminatorWest,g.eveningEquatorialTerminatorWest,csvCell(g.source),g.localSolarTimeHours,g.geocentricRightAscensionHours ?: "",g.geocentricDeclination ?: "").joinToString(",")+"\r\n"
    fun altitudeCsv(samples:List<SkySample>):String = "utc,mars_altitude_airless_deg,sun_altitude_airless_deg\r\n"+
        samples.joinToString("\r\n",postfix="\r\n"){"${it.instant},${it.marsAltitude ?: ""},${it.sunAltitude ?: ""}"}
    fun seasonCsv(events:List<SeasonEvent>):String = "event,utc,solar_longitude_deg,source,description\r\n"+
        events.joinToString("\r\n",postfix="\r\n"){"${it.kind},${it.instant},${it.solarLongitude ?: ""},${csvCell(it.source)},${csvCell(it.description.orEmpty())}"}
    fun featuresCsv(nights:List<FeatureNight>):String = buildString {
        append("feature,event,start_utc,end_utc,source,status\r\n")
        nights.forEach {n->
            n.intervals.forEach {w->append(listOf(n.feature.name,"OBSERVING_WINDOW",w.start.toString(),w.end.toString(),n.feature.source,"experimental_5_min_samples").joinToString(",",transform=::csvCell));append("\r\n")}
            n.transits.forEach {t->append(listOf(n.feature.name,"CENTRAL_MERIDIAN",t.toString(),"",n.feature.source,"experimental").joinToString(",",transform=::csvCell));append("\r\n")}
        }
    }
    data class CalendarEntry(val id:String,val title:String,val start:Instant,val end:Instant?=null)
    fun entriesCalendar(entries:List<CalendarEntry>,created:Instant,description:String="Experimental independently calculated MarsEvents prediction."):String {
        val lines=mutableListOf("BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//MarsEvents//Mars events//EN","CALSCALE:GREGORIAN")
        entries.forEach {e->
            require(e.end==null||e.end>e.start)
            val id=UUID.nameUUIDFromBytes(e.id.toByteArray(Charsets.UTF_8))
            lines+=listOf("BEGIN:VEVENT","UID:$id@marsevents.local","DTSTAMP:${utc.format(created)}","DTSTART:${utc.format(e.start)}")
            e.end?.let {lines+="DTEND:${utc.format(it)}"}
            lines+=listOf("SUMMARY:${icsEscape(e.title)}","DESCRIPTION:${icsEscape(description)}","END:VEVENT")
        }
        lines+="END:VCALENDAR";return lines.joinToString("\r\n",postfix="\r\n",transform=::fold)
    }
    fun icsEscape(s:String)=s.replace("\\","\\\\").replace("\r\n","\n").replace("\r","\n").replace("\n","\\n").replace(";","\\;").replace(",","\\,")
    fun fold(s:String):String {
        val out=StringBuilder();var bytes=0
        s.codePoints().forEach {cp->val text=String(Character.toChars(cp));val n=text.toByteArray(Charsets.UTF_8).size
            if(bytes+n>75){out.append("\r\n ");bytes=1};out.append(text);bytes+=n}
        return out.toString()
    }
    fun calendar(events:List<Crossing>,siteId:String,created:Instant,title:(Crossing.Kind)->String={it.name.replace('_',' ')},description:String="Experimental computed crossing. ${AstronomyEngine.source}. Location redacted."):String {
        val lines=mutableListOf("BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//MarsEvents//Observing calendar//EN","CALSCALE:GREGORIAN")
        events.forEach {e->
            val id=UUID.nameUUIDFromBytes("$siteId|${e.kind}|${e.instant}".toByteArray(Charsets.UTF_8))
            lines+=listOf("BEGIN:VEVENT","UID:$id@marsevents.local","DTSTAMP:${utc.format(created)}","DTSTART:${utc.format(e.instant)}",
                "SUMMARY:${icsEscape(title(e.kind))}","DESCRIPTION:${icsEscape(description)}","END:VEVENT")
        }
        lines+="END:VCALENDAR";return lines.joinToString("\r\n",postfix="\r\n",transform=::fold)
    }
}

object SiteBackup {
    const val maxBytes=1_048_576
    fun encode(sites:List<Site>):String {
        require(sites.size<=100)
        val root=JsonObject();root.addProperty("format","MarsEvents-sites");root.addProperty("version",1)
        val a=JsonArray();sites.forEach {s->val o=JsonObject();o.addProperty("id",s.id);o.addProperty("name",s.name);o.addProperty("latitude",s.latitude);o.addProperty("longitude",s.longitude);o.addProperty("elevation",s.elevation);o.addProperty("zoneId",s.zoneId);o.addProperty("horizon",s.horizon);a.add(o)}
        root.add("sites",a);return GsonBuilder().setPrettyPrinting().create().toJson(root)
    }
    fun decode(text:String):List<Site> {
        require(text.toByteArray(Charsets.UTF_8).size<=maxBytes)
        val reader=JsonReader(StringReader(text)).apply {strictness=Strictness.STRICT;nestingLimit=16}
        val root=JsonParser.parseReader(reader).asJsonObject
        require(reader.peek()==JsonToken.END_DOCUMENT)
        require(root.get("format").asString=="MarsEvents-sites" && root.get("version").asString=="1")
        val a=root.getAsJsonArray("sites");require(a.size()<=100)
        val result=a.map {element->val s=element.asJsonObject
            Site(s.get("id").asString,s.get("name").asString,s.get("latitude").asDouble,s.get("longitude").asDouble,s.get("elevation").asDouble,s.get("zoneId").asString,s.get("horizon").asDouble)
        }
        require(result.map{it.id}.distinct().size==result.size)
        return result
    }
    /** Keep existing records; skip identical imports; deterministically remap conflicting IDs. */
    fun merge(existing:List<Site>,incoming:List<Site>):List<Site> {
        val result=existing.toMutableList()
        for(site in incoming) {
            if(site in result)continue
            var candidate=site;var suffix=0
            while(result.any{it.id==candidate.id && it!=candidate}) {
                candidate=site.copy(id=UUID.nameUUIDFromBytes((site.toString()+"|"+suffix++).toByteArray()).toString())
            }
            if(candidate !in result)result+=candidate
        }
        require(result.size<=100);return result
    }
}
