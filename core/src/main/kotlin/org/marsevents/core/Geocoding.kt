package org.marsevents.core
import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.net.URLEncoder
import java.time.ZoneId
import java.util.Locale
object GeocodingContract {
 const val endpoint="https://geocoding-api.open-meteo.com/v1/search"
 fun url(query:String,language:String="en",base:String=endpoint):String {
  val q=query.trim();require(q.length in 2..100);require(language.matches(Regex("[a-z]{2}")))
  return "$base?name=${URLEncoder.encode(q,"UTF-8")}&count=8&language=$language&format=json"
 }
 fun decode(text:String):List<City> {
  require(text.toByteArray().size<=262144)
  val reader=JsonReader(StringReader(text)).apply{strictness=Strictness.STRICT;nestingLimit=12};val root=JsonParser.parseReader(reader).asJsonObject;require(reader.peek()==JsonToken.END_DOCUMENT)
  require(root["error"]?.asBoolean!=true)
  val a=root.getAsJsonArray("results") ?: return emptyList();require(a.size()<=8)
  val list=a.map{v->val o=v.asJsonObject;val id=o["id"].asString.toLong();require(id>0)
   val name=o["name"].asString;val country=o["country_code"].asString;val lat=o["latitude"].asDouble;val lon=o["longitude"].asDouble;val elevation=o["elevation"].asDouble;val zone=o["timezone"].asString
   require(name.isNotBlank()&&name.length<=200&&country.matches(Regex("[A-Z]{2}")))
   require(lat.isFinite()&&lat in -90.0..90.0&&lon.isFinite()&&lon in -180.0..180.0&&elevation.isFinite()&&elevation in -500.0..10000.0&&zone in ZoneId.getAvailableZoneIds())
   City(id.toString(),name,country,lat,lon,elevation,zone,"")}
  require(list.map{it.id}.distinct().size==list.size);return list
 }
}
