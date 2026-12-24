package org.marsevents.core

import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.*
import java.net.*
import java.time.*

object CampaignSources {
    const val relay="https://snowy-limit-3c3cphemu-obs.xavier-meex.workers.dev"
    const val bulletin="$relay/comea"
    const val alerts="https://ntfy.comea.space/mars-aurora/json?poll=1&since=168h"
}
enum class SolarWindLevel(val key:String,val range:String) {
    CALM("calm","< 370 km/s"),NORMAL("normal","370–450 km/s"),ACTIVE("active","450–600 km/s"),HIGH("high","≥ 600 km/s");
    companion object {fun parse(s:String)=entries.single{it.key==s}}
}
data class CampaignDay(val date:LocalDate,val level:SolarWindLevel,val previousRotation:Boolean,val cme:Boolean)
data class PolarPosition(val angle:Double,val radiusAu:Double)
data class CmeArc(val angle:Double,val radiusAu:Double,val halfWidth:Double)
data class SolarWindMap(val angularCells:Int,val minimumRadiusAu:Double,val maximumRadiusAu:Double,val cells:String,val earth:PolarPosition,val mars:PolarPosition,val cmes:List<CmeArc>)
data class CampaignBulletin(val updated:Instant,val days:List<CampaignDay>,val maps:Map<LocalDate,SolarWindMap>) {
    fun stale(now:Instant)=updated>now.plusSeconds(300)||Duration.between(updated,now)>Duration.ofHours(6)
    fun csv()="date,solar_wind_level,rotation_prediction,possible_cme,source_updated_utc\r\n"+days.joinToString(""){"${it.date},${it.level.key},${it.previousRotation},${it.cme},$updated\r\n"}
}
data class CampaignAlert(val id:String,val time:Instant,val title:String,val message:String,val priority:Int,val tags:List<String>)
object PublicJson {
    const val maxBytes=2_097_152
    fun parse(text:String):JsonElement {
        require(text.toByteArray(Charsets.UTF_8).size<=maxBytes)
        val reader=JsonReader(StringReader(text)).apply{strictness=Strictness.STRICT;nestingLimit=20}
        return JsonParser.parseReader(reader).also{require(reader.peek()==JsonToken.END_DOCUMENT)}
    }
    fun number(v:JsonElement,min:Double,max:Double):Double=v.asDouble.also{require(it.isFinite()&&it in min..max)}
    fun text(v:JsonElement,max:Int)=v.asString.also{require(it.length<=max)}
}
object CampaignContract {
    fun decode(text:String):CampaignBulletin {
        val root=PublicJson.parse(text).asJsonObject;require(root["ok"].asBoolean)
        val updated=Instant.ofEpochMilli(root["t"].asString.toLong());val d=root.getAsJsonObject("days");require(d.size() in 1..90)
        val days=d.entrySet().map{(date,value)->val v=value.asJsonObject
            fun flag(k:String):Boolean {val n=v[k].asString.toInt();require(n in 0..1);return n==1}
            CampaignDay(LocalDate.parse(date),SolarWindLevel.parse(v["l"].asString),flag("p"),flag("c"))
        }.sortedBy{it.date}
        val maps=mutableMapOf<LocalDate,SolarWindMap>();val m=root.get("map")?.takeUnless{it.isJsonNull}?.asJsonObject
        if(m!=null) {
            val n=m["n_theta"].asString.toInt();require(n in 12..720)
            val r0=PublicJson.number(m["r_min"],0.0,5.0);val r1=PublicJson.number(m["r_max"],r0+.001,10.0)
            m.getAsJsonObject("days").entrySet().forEach{(date,value)->
                val day=LocalDate.parse(date);require(days.any{it.date==day});val v=value.asJsonObject
                val cells=PublicJson.text(v["cells"],200000);require(cells.length%n==0&&cells.length/n in 2..400&&cells.all{it in '0'..'3'})
                fun position(k:String):PolarPosition {val a=v.getAsJsonArray(k);require(a.size()==2);return PolarPosition(PublicJson.number(a[0],-360.0,360.0),PublicJson.number(a[1],0.0,10.0))}
                val cmes=v.getAsJsonArray("cme")?.map{val a=it.asJsonArray;require(a.size()==3);CmeArc(PublicJson.number(a[0],-360.0,360.0),PublicJson.number(a[1],0.0,10.0),PublicJson.number(a[2],0.0,180.0))}.orEmpty();require(cmes.size<=100)
                maps[day]=SolarWindMap(n,r0,r1,cells,position("earth"),position("mars"),cmes)
            }
        }
        return CampaignBulletin(updated,days,maps)
    }
    fun alerts(text:String):List<CampaignAlert> {
        require(text.toByteArray().size<=PublicJson.maxBytes)
        return text.lineSequence().filter{it.isNotBlank()}.mapNotNull{line->
            val o=PublicJson.parse(line).asJsonObject
            if(o["event"]?.asString!="message")null else {
                val priority=o["priority"]?.asInt ?: 3;require(priority in 1..5)
                val tags=o.getAsJsonArray("tags")?.map{PublicJson.text(it,100)}.orEmpty();require(tags.size<=50)
                CampaignAlert(PublicJson.text(o["id"],128),Instant.ofEpochSecond(o["time"].asString.toLong()),o["title"]?.let{PublicJson.text(it,512)}.orEmpty(),o["message"]?.let{PublicJson.text(it,16384)}.orEmpty(),priority,tags)
            }
        }.take(1001).toList().also{require(it.size<=1000)}.distinctBy{it.id}.sortedByDescending{it.time}
    }
}
sealed interface PublicFeedResult {
    data class Success(val text:String,val received:Instant):PublicFeedResult
    data class HttpError(val status:Int,val retryAfterSeconds:Long?):PublicFeedResult
    data object Timeout:PublicFeedResult
    data object InvalidData:PublicFeedResult
    data object Unavailable:PublicFeedResult
}
/** Explicit GET only; no automatic retries, cookies, redirect following or location parameters. */
class PublicFeedClient(private val timeoutMillis:Int=15000) {
    init {require(timeoutMillis in 100..30000)}
    fun fetch(endpoint:String):PublicFeedResult {
        val uri=URI.create(endpoint);require(uri.scheme=="https"||(uri.scheme=="http"&&uri.host in setOf("localhost","127.0.0.1")))
        val connection=uri.toURL().openConnection() as HttpURLConnection;val began=System.nanoTime()
        return try {
            connection.requestMethod="GET";connection.connectTimeout=minOf(timeoutMillis,5000);connection.readTimeout=minOf(timeoutMillis,5000);connection.instanceFollowRedirects=false
            connection.setRequestProperty("Accept","application/json, application/x-ndjson");connection.setRequestProperty("User-Agent","MarsEvents/0.1")
            val code=connection.responseCode
            if(code!=200)PublicFeedResult.HttpError(code,connection.getHeaderField("Retry-After")?.toLongOrNull()?.coerceIn(0,86400)) else {
                require(connection.contentLengthLong<=PublicJson.maxBytes)
                val bytes=connection.inputStream.use{input->val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true){if((System.nanoTime()-began)/1_000_000>timeoutMillis)throw SocketTimeoutException();val n=input.read(buffer);if(n<0)break;require(out.size()+n<=PublicJson.maxBytes);out.write(buffer,0,n)};out.toByteArray()}
                PublicFeedResult.Success(String(bytes,Charsets.UTF_8),Instant.now())
            }
        }catch(_:SocketTimeoutException){PublicFeedResult.Timeout}catch(_:IOException){PublicFeedResult.Unavailable}catch(_:Exception){PublicFeedResult.InvalidData}finally{connection.disconnect()}
    }
}
