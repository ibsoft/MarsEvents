package org.marsevents
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.io.File
import java.time.Instant
import java.util.UUID
class JournalDeviceTest {
 @Test fun photosLoseMetadataAndPortableBackupRestoresWithoutOverwrite() {
  // Use the test APK's private directory, separate from the app journal.
  val ctx=object:android.content.ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext){
   override fun getFilesDir()=File(baseContext.filesDir,"synthetic-journal-device-test").apply{mkdirs()}
   override fun getCacheDir()=File(baseContext.cacheDir,"synthetic-journal-device-test").apply{mkdirs()}
  };val store=JournalStore(ctx)
  val input=File(ctx.cacheDir,"synthetic-photo.jpg");val bitmap=Bitmap.createBitmap(120,80,Bitmap.Config.ARGB_8888)
  Canvas(bitmap).drawColor(Color.rgb(130,70,30));input.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,95,it)};bitmap.recycle()
  ExifInterface(input.path).apply{setAttribute(ExifInterface.TAG_ARTIST,"SYNTHETIC PRIVATE TEST");setAttribute(ExifInterface.TAG_GPS_LATITUDE,"38/1,0/1,0/1");setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF,"N");setAttribute(ExifInterface.TAG_GPS_LONGITUDE,"24/1,0/1,0/1");setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF,"E");setAttribute(ExifInterface.TAG_ORIENTATION,"6");saveAttributes()}
  val photo=store.addPhoto(Uri.fromFile(input));val exif=ExifInterface(store.photo(photo).path)
  assertNull(exif.getAttribute(ExifInterface.TAG_ARTIST));assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
  val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeFile(store.photo(photo).path,bounds);assertEquals(80,bounds.outWidth);assertEquals(120,bounds.outHeight)
  val session=JournalSession(UUID.randomUUID().toString(),"Synthetic journal fixture",Instant.parse("2026-12-24T20:00:00Z"),"Europe/Athens","Synthetic private site",38.0,24.0,"Synthetic notes\nSecond line","Synthetic rig","Synthetic observed conditions","fixture",5,listOf(photo),"Synthetic test only")
  val original=store.load();store.save(original+session)
  assertEquals(session,store.load().last())
  val redacted=JournalBackup.decode(String(store.backup(listOf(session),false,false)))
  assertNull(redacted.sessions.single().latitude);assertTrue(redacted.sessions.single().photos.isEmpty())
  val full=JournalBackup.decode(String(store.backup(listOf(session),true,true)))
  val copied=store.import(store.load(),full);assertEquals(original.size+2,copied.size);assertNotEquals(session.id,copied.last().id);assertNotEquals(photo,copied.last().photos.single())
  val pdf=File(ctx.cacheDir,"synthetic-journal-report.pdf");pdf.writeBytes(journalReport(listOf(session),store,false,true))
  PdfRenderer(ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY)).use{assertTrue(it.pageCount>=2);it.openPage(0).use{page->val pageBitmap=Bitmap.createBitmap(page.width,page.height,Bitmap.Config.ARGB_8888);page.render(pageBitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);pageBitmap.recycle()}}
  store.save(original);input.delete();pdf.delete()
 }
}
