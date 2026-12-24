package org.marsevents.core

import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.*
import java.net.*
import java.time.*
import java.util.Locale
import kotlin.math.*

enum class WeatherModel(val api:String,val label:String) {
    BEST("best_match","Best Match"), ECMWF("ecmwf_ifs025","ECMWF IFS 0.25°"), GFS("gfs_seamless","NOAA GFS"),
    ICON("icon_seamless","DWD ICON"), FRANCE("meteofrance_seamless","Météo-France"), KNMI("knmi_seamless","KNMI"),
    UKMO("ukmo_seamless","UK Met Office"), METNO("metno_seamless","MET Norway"), GEM("gem_seamless","GEM Canada"), JMA("jma_seamless","JMA Japan")
}

data class WeatherHour(val instant:Instant,val values:Map<String,Double?>)
data class WeatherForecast(val fetched:Instant,val gridLatitude:Double,val gridLongitude:Double,val hours:List<WeatherHour>) {
    fun stale(now:Instant)=Duration.between(fetched,now)>Duration.ofHours(3)||fetched>now.plusSeconds(60)
    fun hourAt(instant:Instant)=hours.find {instant>=it.instant&&instant<it.instant.plusSeconds(3600)}
}
sealed interface WeatherResult {
    data class Success(val forecast:WeatherForecast,val json:String):WeatherResult
    data class HttpError(val code:Int,val retryAfterSeconds:Long?):WeatherResult
    data object Timeout:WeatherResult
    data object Unavailable:WeatherResult
    data object InvalidData:WeatherResult
}
object WeatherContract {
    const val maxBytes=2_097_152
    val levels=listOf(250,300,500,700,850)
    val units=linkedMapOf("temperature_2m" to "°C","dew_point_2m" to "°C","cloud_cover" to "%","wind_gusts_10m" to "m/s","relative_humidity_2m" to "%","precipitation_probability" to "%","precipitation" to "mm",
        "cloud_cover_low" to "%","cloud_cover_mid" to "%","cloud_cover_high" to "%","wind_speed_10m" to "m/s","wind_direction_10m" to "°").apply {
        levels.forEach {put("wind_speed_${it}hPa","m/s");put("wind_direction_${it}hPa","°");put("geopotential_height_${it}hPa","m")}
    }
    fun coordinate(value:Double)=String.format(Locale.ROOT,"%.2f",value)
    fun query(latitude:Double,longitude:Double,model:WeatherModel=WeatherModel.BEST):String {
        require(latitude.isFinite()&&latitude in -90.0..90.0&&longitude.isFinite()&&longitude in -180.0..180.0)
        return linkedMapOf("latitude" to coordinate(latitude),"longitude" to coordinate(longitude),"hourly" to units.keys.joinToString(","),
            "timezone" to "GMT","timeformat" to "unixtime","wind_speed_unit" to "ms","forecast_days" to "16","models" to model.api)
            .entries.joinToString("&"){URLEncoder.encode(it.key,"UTF-8")+"="+URLEncoder.encode(it.value,"UTF-8")}
    }
    fun decode(text:String,fetched:Instant,model:WeatherModel=WeatherModel.BEST):WeatherForecast {
        require(text.toByteArray(Charsets.UTF_8).size<=maxBytes)
        val reader=JsonReader(StringReader(text)).apply {strictness=Strictness.STRICT;nestingLimit=16}
        val root=JsonParser.parseReader(reader).asJsonObject;require(reader.peek()==JsonToken.END_DOCUMENT)
        require(root.get("utc_offset_seconds").asInt==0)
        val unit=root.getAsJsonObject("hourly_units");require(unit.get("time").asString=="unixtime")
        val hourly=root.getAsJsonObject("hourly");val times=hourly.getAsJsonArray("time");require(times.size() in 1..384)
        val arrays=units.mapValues {(key,expected)->
            val rawKey=if(hourly.has(key))key else "${key}_${model.api}"
            hourly.get(rawKey)?.takeUnless{it.isJsonNull}?.asJsonArray?.also {
                require(it.size()==times.size());require(unit.get(rawKey)?.asString==expected)
            }
        }
        val rows=times.mapIndexed {i,t->
            val epoch=t.asString.toLong();val values=arrays.mapValues {(key,a)->
                val item=a?.get(i)
                if(item==null||item.isJsonNull)null else {
                    val d=item.asDouble;require(d.isFinite())
                    // Some ECMWF accumulations produce negative differences. They are unavailable, never clamped to invented zero rain.
                    if(key=="precipitation"&&d<0)return@mapValues null
                    require(when {units[key]=="%"->d in 0.0..100.0;units[key]=="°"->d in 0.0..360.0;(key.startsWith("wind_speed")||key.startsWith("wind_gusts"))->d in 0.0..200.0;key=="precipitation"->d>=0;(key=="temperature_2m"||key=="dew_point_2m")->d in -100.0..70.0;else->true})
                    d
                }
            }
            WeatherHour(Instant.ofEpochSecond(epoch),values)
        }
        require(rows.zipWithNext().all{(a,b)->Duration.between(a.instant,b.instant)==Duration.ofHours(1)})
        val lat=root.get("latitude").asDouble;val lon=root.get("longitude").asDouble
        require(lat.isFinite()&&lat in -90.0..90.0&&lon.isFinite()&&lon in -180.0..180.0)
        return WeatherForecast(fetched,lat,lon,rows)
    }
}
/** Only invoked after explicit user action. Endpoint injection exists for local integration tests. No retries or redirects. */
class WeatherClient(private val endpoint:String="https://api.open-meteo.com/v1/forecast",private val timeoutMillis:Int=15000) {
    init {require(timeoutMillis in 100..30000)}
    fun fetch(latitude:Double,longitude:Double,now:Instant=Instant.now(),model:WeatherModel=WeatherModel.BEST):WeatherResult {
        val query=WeatherContract.query(latitude,longitude,model)
        val connection=URI.create("$endpoint?$query").toURL().openConnection() as HttpURLConnection
        val started=System.nanoTime()
        return try {
            connection.requestMethod="GET";connection.connectTimeout=minOf(timeoutMillis,5000);connection.readTimeout=minOf(timeoutMillis,5000)
            connection.instanceFollowRedirects=false;connection.setRequestProperty("Accept","application/json")
            val code=connection.responseCode
            if(code!=200)WeatherResult.HttpError(code,connection.getHeaderField("Retry-After")?.toLongOrNull()?.coerceIn(0,86400)) else {
                require(connection.contentLengthLong<=WeatherContract.maxBytes)
                val bytes=connection.inputStream.use {input->
                    val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true) {if((System.nanoTime()-started)/1_000_000>timeoutMillis)throw SocketTimeoutException();val n=input.read(buffer);if(n<0)break;require(out.size()+n<=WeatherContract.maxBytes);out.write(buffer,0,n)}
                    out.toByteArray()
                }
                val text=String(bytes,Charsets.UTF_8)
                WeatherResult.Success(WeatherContract.decode(text,now,model),text)
            }
        }catch(_:SocketTimeoutException){WeatherResult.Timeout}catch(_:IOException){WeatherResult.Unavailable}catch(_:Exception){WeatherResult.InvalidData}
        finally {connection.disconnect()}
    }
}
