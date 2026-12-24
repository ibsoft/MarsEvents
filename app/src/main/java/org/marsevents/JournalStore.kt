package org.marsevents

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.util.AtomicFile
import android.util.Base64
import org.marsevents.core.*
import java.io.*
import java.util.UUID

internal class JournalStore(private val context:Context) {
 private val root=File(context.filesDir,"journal").apply{mkdirs()}
 val photos=File(root,"photos").apply{mkdirs()}
 private val index=AtomicFile(File(root,"index-v1.json"))
 fun load()=if(index.baseFile.exists())JournalBackup.decode(String(index.readFully())).sessions else emptyList()
 @Synchronized fun save(rows:List<JournalSession>) {
  val bytes=JournalBackup.index(rows).toByteArray();val out=index.startWrite()
  try{out.write(bytes);index.finishWrite(out)}catch(e:Exception){index.failWrite(out);throw e}
  val keep=rows.flatMap{it.photos}.toSet();photos.listFiles()?.filter{it.name !in keep}?.forEach{it.delete()}
 }
 fun photo(id:String):File {require(id.matches(Regex("[a-f0-9-]{36}\\.jpg")));return File(photos,id)}
 fun addPhoto(uri:Uri):String=checkNotNull(context.contentResolver.openInputStream(uri)).use{normalize(it)}
 private fun normalize(input:InputStream):String {
  val temp=File.createTempFile("journal-photo-",".tmp",context.cacheDir)
  try {
   temp.outputStream().use{out->val buffer=ByteArray(8192);var count=0;while(true){val n=input.read(buffer);if(n<0)break;count+=n;require(count<=20_971_520);out.write(buffer,0,n)}}
   val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeFile(temp.path,bounds)
   require(bounds.outWidth>0&&bounds.outHeight>0&&bounds.outWidth.toLong()*bounds.outHeight<=100_000_000L)
   var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>2048)sample*=2
   val decoded=checkNotNull(BitmapFactory.decodeFile(temp.path,BitmapFactory.Options().apply{inSampleSize=sample}))
   val orientation=runCatching{ExifInterface(temp.path).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)}.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
   val matrix=Matrix().apply{when(orientation){2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f);5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f);7->{setRotate(270f);postScale(-1f,1f)};8->setRotate(270f)}}
   val rotated=Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true)
   val id=UUID.randomUUID().toString()+".jpg";val target=photo(id)
   try{target.outputStream().use{check(rotated.compress(Bitmap.CompressFormat.JPEG,90,it))};require(target.length()<=4_194_304)}catch(e:Exception){target.delete();throw e}finally{if(rotated!==decoded)rotated.recycle();decoded.recycle()}
   return id
  }finally{temp.delete()}
 }
 fun backup(rows:List<JournalSession>,location:Boolean,includePhotos:Boolean):ByteArray {
  val images=if(includePhotos)rows.flatMap{it.photos}.distinct().associateWith{id->val file=photo(id);require(file.length()<=4_194_304);Base64.encodeToString(file.readBytes(),Base64.NO_WRAP)}else emptyMap()
  return JournalBackup.encode(rows,location,images).toByteArray()
 }
 fun readBackup(uri:Uri):JournalBackup.Bundle=checkNotNull(context.contentResolver.openInputStream(uri)).use{input->
  val out=ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=JournalBackup.maxBytes);out.write(buffer,0,n)};JournalBackup.decode(out.toString("UTF-8"))
 }
 @Synchronized fun import(existing:List<JournalSession>,bundle:JournalBackup.Bundle):List<JournalSession> {
  require(existing.size+bundle.sessions.size<=1000)
  val added=mutableListOf<String>()
  try {
   val ids=bundle.sessions.flatMap{it.photos}.distinct().associateWith {old->val text=checkNotNull(bundle.images[old]);require(text.isNotEmpty()&&text.length<=5_592_408);val bytes=Base64.decode(text,Base64.DEFAULT);normalize(bytes.inputStream()).also{added+=it}}
   val rows=JournalBackup.importCopies(existing,bundle.sessions.map{it.copy(photos=it.photos.map{old->checkNotNull(ids[old])})})
   save(rows);return rows
  }catch(e:Exception){added.forEach{photo(it).delete()};throw e}
 }
}
internal fun journalReport(rows:List<JournalSession>,store:JournalStore,location:Boolean,photos:Boolean):ByteArray {
 val pdf=PdfDocument();val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.rgb(35,42,52);textSize=11f}
 var page:PdfDocument.Page?=null;var y=0f;var count=0
 fun newPage(){page?.let{pdf.finishPage(it)};page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,++count).create());y=48f
  val c=checkNotNull(page).canvas;paint.textSize=21f;paint.color=Color.rgb(137,62,34);c.drawText(AppText.get(R.string.ui_14),38f,y,paint);y+=30;paint.textSize=10f;paint.color=Color.DKGRAY;c.drawText(AppText.get(R.string.ui_15, count),38f,817f,paint);paint.textSize=11f}
 fun line(text:String,bold:Boolean=false){paint.typeface=if(bold)Typeface.create(Typeface.SANS_SERIF,Typeface.BOLD)else Typeface.create(Typeface.SANS_SERIF,Typeface.NORMAL)
  text.split('\n').forEach{raw->var remaining=raw.ifEmpty{" "};while(remaining.isNotEmpty()){if(page==null||y>770)newPage();val n=paint.breakText(remaining,true,519f,null).coerceAtLeast(1);checkNotNull(page).canvas.drawText(remaining.take(n),38f,y,paint);y+=16;remaining=remaining.drop(n)}}}
 try {
  rows.forEachIndexed{i,s->if(i>0)newPage()
   line(s.title,true);line(AppText.get(R.string.ui_16, s.instant));line(AppText.get(R.string.ui_17, s.instant.atZone(java.time.ZoneId.of(s.zone))))
   line(if(location)AppText.get(R.string.ui_18, s.siteName, s.latitude ?: "", s.longitude ?: "")else AppText.get(R.string.ui_19))
   line(AppText.get(R.string.ui_20, s.rating, s.tags));line(AppText.get(R.string.ui_21),true);line(s.equipment.ifBlank{AppText.get(R.string.ui_22)});line(AppText.get(R.string.ui_23),true);line(s.conditions.ifBlank{AppText.get(R.string.ui_22)});line(AppText.get(R.string.ui_24),true);line(s.notes.ifBlank{AppText.get(R.string.ui_25)});line(AppText.get(R.string.ui_26),true);line(s.science.ifBlank{AppText.get(R.string.ui_27)})
   if(photos)s.photos.forEach{id->val bitmap=BitmapFactory.decodeFile(store.photo(id).path) ?: error(AppText.get(R.string.ui_28));try{newPage();line(s.title+AppText.get(R.string.ui_29),true);val scale=minOf(519f/bitmap.width,650f/bitmap.height);val w=bitmap.width*scale;val h=bitmap.height*scale;checkNotNull(page).canvas.drawBitmap(bitmap,null,RectF(38f,y,38f+w,y+h),paint);y+=h+18;line(AppText.get(R.string.ui_30))}finally{bitmap.recycle()}}
  }
  page?.let{pdf.finishPage(it)};page=null
  return ByteArrayOutputStream().use{pdf.writeTo(it);it.toByteArray()}
 }finally{page?.let{pdf.finishPage(it)};pdf.close()}
}
