package org.marsevents.core

import com.google.gson.*
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.util.UUID
import kotlin.math.*

data class Equipment(val id:String,val name:String,val telescopeType:String,val apertureMm:Double,val focalMm:Double,
 val multiplier:Double,val obstructionPercent:Double,val eyepieceMm:Double,val apparentFieldDeg:Double,val fieldStopMm:Double?,
 val sensorWidthMm:Double,val sensorHeightMm:Double,val pixelMicrons:Double,val binning:Int,val mount:String,val rotationDeg:Double,val mirror:Boolean) {
 init {
  require(id.length in 1..80&&name.isNotBlank()&&name.length<=120&&telescopeType.length<=120&&mount.length<=120)
  fun valid(v:Double,a:Double,b:Double)=v.isFinite()&&v in a..b
  require(valid(apertureMm,1.0,10000.0)&&valid(focalMm,1.0,100000.0)&&valid(multiplier,.05,20.0))
  require(valid(obstructionPercent,0.0,99.0)&&valid(eyepieceMm,.1,200.0)&&valid(apparentFieldDeg,1.0,180.0))
  require(fieldStopMm==null||valid(fieldStopMm,.1,200.0))
  require(valid(sensorWidthMm,.1,200.0)&&valid(sensorHeightMm,.1,200.0)&&valid(pixelMicrons,.1,100.0)&&binning in 1..16&&valid(rotationDeg,-360.0,360.0))
 }
 val effectiveFocalMm get()=focalMm*multiplier
 val focalRatio get()=effectiveFocalMm/apertureMm
 val magnification get()=effectiveFocalMm/eyepieceMm
 val exitPupilMm get()=apertureMm/magnification
 val eyepieceFieldDeg get()=fieldStopMm?.let{Math.toDegrees(it/effectiveFocalMm)} ?: apparentFieldDeg/magnification
 val pixelScaleArcsec get()=206.26480624709636*pixelMicrons*binning/effectiveFocalMm
 val cameraWidthDeg get()=Math.toDegrees(2*atan(sensorWidthMm/(2*effectiveFocalMm)))
 val cameraHeightDeg get()=Math.toDegrees(2*atan(sensorHeightMm/(2*effectiveFocalMm)))
 fun diskPixels(diameterArcsec:Double)=diameterArcsec/pixelScaleArcsec
}
object EquipmentBackup {
 const val maxBytes=1_048_576
 fun encode(rigs:List<Equipment>):String {
  require(rigs.size<=200)
  return JsonObject().apply{addProperty("schema",1);addProperty("kind","MarsEvents equipment");add("equipment",Gson().toJsonTree(rigs))}.toString()
 }
 fun decode(text:String):List<Equipment> {
  require(text.toByteArray().size<=maxBytes)
  val reader=JsonReader(StringReader(text)).apply{strictness=Strictness.STRICT;nestingLimit=8}
  val root=JsonParser.parseReader(reader).asJsonObject;require(reader.peek()==JsonToken.END_DOCUMENT)
  require(root["schema"].asInt==1&&root["kind"].asString=="MarsEvents equipment")
  val rows=root.getAsJsonArray("equipment");require(rows.size()<=200)
  val list=rows.map{row->val o=row.asJsonObject
   fun s(k:String)=o[k].asString
   fun d(k:String)=o[k].asDouble
   val bin=d("binning");require(bin==bin.toInt().toDouble())
   Equipment(s("id"),s("name"),s("telescopeType"),d("apertureMm"),d("focalMm"),d("multiplier"),d("obstructionPercent"),d("eyepieceMm"),d("apparentFieldDeg"),o["fieldStopMm"]?.takeUnless{it.isJsonNull}?.asDouble,d("sensorWidthMm"),d("sensorHeightMm"),d("pixelMicrons"),bin.toInt(),s("mount"),d("rotationDeg"),o["mirror"].asBoolean)
  };require(list.map{it.id}.distinct().size==list.size);return list
 }
 fun merge(existing:List<Equipment>,incoming:List<Equipment>):List<Equipment> {
  require(existing.size+incoming.size<=200)
  val ids=existing.map{it.id}.toMutableSet()
  return existing+incoming.map{rig->if(ids.add(rig.id))rig else rig.copy(id=UUID.randomUUID().toString()).also{ids.add(it.id)}}
 }
 fun csv(rigs:List<Equipment>)="name,aperture_mm,effective_focal_mm,f_ratio,magnification,exit_pupil_mm,eyepiece_field_deg,pixel_scale_arcsec,camera_width_deg,camera_height_deg\r\n"+rigs.joinToString("\r\n",postfix="\r\n"){r->listOf(Exports.csvCell(r.name),r.apertureMm,r.effectiveFocalMm,r.focalRatio,r.magnification,r.exitPupilMm,r.eyepieceFieldDeg,r.pixelScaleArcsec,r.cameraWidthDeg,r.cameraHeightDeg).joinToString(",")}
}
