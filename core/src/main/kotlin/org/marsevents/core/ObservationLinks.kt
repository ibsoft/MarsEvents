package org.marsevents.core

import java.net.URI
import java.net.URLEncoder
import java.net.URLDecoder
import java.time.Instant

data class SharedObservation(val instant:Instant,val site:Site?)
object ObservationLinks {
    fun create(instant:Instant,site:Site?=null):String {
        require(AstronomyEngine().supported(instant))
        val values=linkedMapOf("utc" to instant.toString())
        site?.let {values["lat"]=it.latitude.toString();values["lon"]=it.longitude.toString();values["elevation"]=it.elevation.toString();values["zone"]=it.zoneId;values["horizon"]=it.horizon.toString()}
        return "marsevents://observe?"+values.entries.joinToString("&"){it.key+"="+URLEncoder.encode(it.value,"UTF-8")}
    }
    fun parse(text:String):SharedObservation {
        require(text.length<=2048)
        val uri=URI(text)
        require(uri.scheme=="marsevents"&&uri.host=="observe"&&uri.port == -1&&uri.userInfo==null&&uri.fragment==null&&(uri.path.isNullOrEmpty()||uri.path=="/"))
        val values=linkedMapOf<String,String>()
        for(part in requireNotNull(uri.rawQuery).split('&')) {
            val p=part.split('=',limit=2);require(p.size==2)
            val key=URLDecoder.decode(p[0],"UTF-8");require(key in setOf("utc","lat","lon","elevation","zone","horizon")&&key !in values)
            values[key]=URLDecoder.decode(p[1],"UTF-8")
        }
        val instant=Instant.parse(requireNotNull(values["utc"]));require(AstronomyEngine().supported(instant))
        val site=if(values.size==1)null else {
            require(values.keys==setOf("utc","lat","lon","elevation","zone","horizon"))
            Site("shared","Shared site",values.getValue("lat").toDouble(),values.getValue("lon").toDouble(),values.getValue("elevation").toDouble(),values.getValue("zone"),values.getValue("horizon").toDouble())
        }
        return SharedObservation(instant,site)
    }
}
