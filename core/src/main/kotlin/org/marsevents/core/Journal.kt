package org.marsevents.core

import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.time.*
import java.util.UUID

data class JournalSession(val id:String,val title:String,val instant:Instant,val zone:String,val siteName:String,val latitude:Double?,val longitude:Double?,
 val notes:String,val equipment:String,val conditions:String,val tags:String,val rating:Int,val photos:List<String>,val science:String) {
 init {
  require(id.matches(Regex("[A-Za-z0-9_-]{1,80}")));require(title.isNotBlank()&&title.length<=200)
  require(instant>=Instant.parse("1900-01-01T00:00:00Z")&&instant<Instant.parse("2201-01-01T00:00:00Z"));ZoneId.of(zone)
  require(siteName.length<=200&&notes.length<=20000&&equipment.length<=10000&&conditions.length<=10000&&tags.length<=500&&science.length<=10000)
  require((latitude==null)==(longitude==null));require(latitude==null||(latitude.isFinite()&&latitude in -90.0..90.0));require(longitude==null||(longitude.isFinite()&&longitude in -180.0..180.0))
  require(rating in 0..5&&photos.size<=12&&photos.distinct().size==photos.size&&photos.all{it.matches(Regex("[a-f0-9-]{36}\\.jpg"))})
 }
}
object JournalBackup {
 const val maxBytes=33_554_432
 fun encode(sessions:List<JournalSession>,includeLocation:Boolean=false,images:Map<String,String> = emptyMap()):String {
  require(sessions.size<=1000)
  val rows=JsonArray();sessions.forEach {s->rows.add(JsonObject().apply{
   addProperty("id",s.id);addProperty("title",s.title);addProperty("instant",s.instant.toString());addProperty("zone",s.zone)
   addProperty("siteName",if(includeLocation)s.siteName else "Private site")
   if(includeLocation&&s.latitude!=null){addProperty("latitude",s.latitude);addProperty("longitude",s.longitude)}
   addProperty("notes",s.notes);addProperty("equipment",s.equipment);addProperty("conditions",s.conditions);addProperty("tags",s.tags);addProperty("rating",s.rating);addProperty("science",s.science)
   add("photos",JsonArray().apply{s.photos.filter{it in images}.forEach{add(it)}})
  })}
  val result=JsonObject().apply{addProperty("schema",1);addProperty("kind","MarsEvents journal");add("sessions",rows);add("images",JsonObject().apply{images.forEach{(id,data)->addProperty(id,data)}})}.toString()
  require(result.toByteArray().size<=maxBytes);return result
 }
 /** Internal index retains photo names without embedding image data. */
 fun index(sessions:List<JournalSession>):String=encode(sessions,true,sessions.flatMap{it.photos}.distinct().associateWith{""})
 data class Bundle(val sessions:List<JournalSession>,val images:Map<String,String>)
 fun decode(text:String):Bundle {
  require(text.toByteArray().size<=maxBytes)
  val reader=JsonReader(StringReader(text)).apply{strictness=Strictness.STRICT;nestingLimit=10}
  val root=JsonParser.parseReader(reader).asJsonObject;require(reader.peek()==JsonToken.END_DOCUMENT)
  require(root["schema"].asInt==1&&root["kind"].asString=="MarsEvents journal")
  val rows=root.getAsJsonArray("sessions");require(rows.size()<=1000)
  val images=root.getAsJsonObject("images").entrySet().associate{(k,v)->require(k.matches(Regex("[a-f0-9-]{36}\\.jpg")));k to v.asString};require(images.size<=12000)
  val sessions=rows.map{v->val o=v.asJsonObject;fun s(k:String)=o[k].asString
   val rating=o["rating"].asDouble;require(rating==rating.toInt().toDouble())
   JournalSession(s("id"),s("title"),Instant.parse(s("instant")),s("zone"),s("siteName"),o["latitude"]?.takeUnless{it.isJsonNull}?.asDouble,o["longitude"]?.takeUnless{it.isJsonNull}?.asDouble,s("notes"),s("equipment"),s("conditions"),s("tags"),rating.toInt(),o.getAsJsonArray("photos").map{it.asString},s("science"))
  };require(sessions.map{it.id}.distinct().size==sessions.size);require(sessions.flatMap{it.photos}.all{it in images});return Bundle(sessions,images)
 }
 fun csv(sessions:List<JournalSession>,includeLocation:Boolean=false):String="id,title,utc,local,site,latitude,longitude,rating,tags,equipment,conditions,notes,science\r\n"+sessions.joinToString("\r\n",postfix="\r\n"){s->listOf(s.id,s.title,s.instant.toString(),s.instant.atZone(ZoneId.of(s.zone)).toString(),if(includeLocation)s.siteName else "Private site",if(includeLocation)s.latitude?.toString().orEmpty()else"",if(includeLocation)s.longitude?.toString().orEmpty()else"",s.rating.toString(),s.tags,s.equipment,s.conditions,s.notes,s.science).joinToString(","){Exports.csvCell(it)}}
 fun importCopies(existing:List<JournalSession>,incoming:List<JournalSession>):List<JournalSession> {
  require(existing.size+incoming.size<=1000);val ids=existing.map{it.id}.toMutableSet()
  return existing+incoming.map{s->if(ids.add(s.id))s else s.copy(id=UUID.randomUUID().toString()).also{ids.add(it.id)}}
 }
}
