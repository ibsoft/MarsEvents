package org.marsevents.core
import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.time.Instant

data class RoverPosition(val latitude:Double,val longitude:Double,val sol:Int,val reportedEarthDate:String?,val received:Instant)
object RoverPositions {
 val urls=mapOf("curiosity" to "https://mars.nasa.gov/mmgis-maps/MSL/Layers/json/MSL_waypoints_current.json","perseverance" to "https://mars.nasa.gov/mmgis-maps/M20/Layers/json/M20_waypoints_current.json","ingenuity" to "https://mars.nasa.gov/mmgis-maps/M20/Layers/json/m20_heli_waypoints_current.json")
 fun decode(text:String,received:Instant):RoverPosition {
  require(text.toByteArray().size<=262144)
  val reader=JsonReader(StringReader(text)).apply{strictness=Strictness.STRICT;nestingLimit=16};val root=JsonParser.parseReader(reader).asJsonObject;require(reader.peek()==JsonToken.END_DOCUMENT)
  require(root["type"].asString=="FeatureCollection");val features=root["features"].asJsonArray;require(features.size() in 1..20)
  val rows=features.map{f->val o=f.asJsonObject;val g=o["geometry"].asJsonObject;require(g["type"].asString=="Point");val xy=g["coordinates"].asJsonArray;require(xy.size() in 2..3)
   val lon=xy[0].asDouble;val lat=xy[1].asDouble;val p=o["properties"].asJsonObject;val sol=(p["sol"] ?: p["Sol"]).asDouble
   require(lat.isFinite()&&lat in -90.0..90.0&&lon.isFinite()&&lon in -180.0..360.0&&sol.isFinite()&&sol in 0.0..100000.0&&sol%1.0==0.0)
   RoverPosition(lat,if(lon>180)lon-360 else lon,sol.toInt(),p["Earth_Date"]?.asString?.take(100),received)}
  return rows.maxBy{it.sol}
 }
}
