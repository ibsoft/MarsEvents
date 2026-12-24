package org.marsevents

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.io.File
import java.time.Instant

class ExportDeviceTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val instant=Instant.parse("2025-01-15T20:00:00Z")
    @Test fun pngAndPdfDecodeInAndroidReaders() {
        val g=(MarsScience().geometry(instant) as Calculation.Available).value
        val map=MarsTexture.load(context)
        val png=imageExport(g,map)
        val bitmap=BitmapFactory.decodeByteArray(png,0,png.size)
        assertNotNull(bitmap);assertEquals(1200,bitmap.width);assertEquals(1400,bitmap.height)
        assertTrue("Globe must differ from background",bitmap.getPixel(600,650)!=bitmap.getPixel(20,650));bitmap.recycle()
        val data=ScreenData(emptyList(),Calculation.Unavailable,Calculation.Available(g),emptyList(),emptyList())
        val pdf=File(context.cacheDir,"export-verification.pdf")
        try {
            pdf.writeBytes(reportExport(data,map))
            ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY).use {fd->PdfRenderer(fd).use {reader->
                assertEquals(1,reader.pageCount)
                reader.openPage(0).use {page->
                    assertEquals(595,page.width);assertEquals(842,page.height)
                    val preview=Bitmap.createBitmap(595,842,Bitmap.Config.ARGB_8888)
                    page.render(preview,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    assertTrue("Rendered globe",preview.getPixel(297,260)!=Color.WHITE);preview.recycle()
                }
            }}
        } finally {pdf.delete()}
    }
    @Test fun redRenderHasNoGreenOrBlueAndTransparentCorners() {
        val g=(MarsScience().geometry(instant) as Calculation.Available).value
        val b=renderMarsBitmap(g,true,64,MarsTexture.load(context))
        assertEquals(0,Color.alpha(b.getPixel(0,0)))
        for(y in 0 until 64)for(x in 0 until 64){val c=b.getPixel(x,y);assertEquals(0,Color.green(c));assertEquals(0,Color.blue(c))}
        b.recycle()
    }
}
