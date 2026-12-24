package org.marsevents

import android.graphics.Color
import org.junit.Test
import org.junit.Assert.*
import org.marsevents.core.*
import java.time.Instant

class MapExportDeviceTest {
    @Test fun magneticTextureUsesPublishedCellsAndHeightGuidesSurviveExport() {
        val map=MagneticTexture.load()
        val negative=map.pixels[144*360+351]
        assertTrue(Color.blue(negative)>Color.red(negative))
        val positive=map.pixels[44*360+20]
        assertTrue(Color.red(positive)>Color.blue(positive))
        val g=(MarsScience().geometry(Instant.parse("2026-12-23T20:00:00Z")) as Calculation.Available).value
        val plain=animationFrame(g,map,false,true,0f,false,1f,true,0f,0f)
        val guides=animationFrame(g,map,false,true,0f,false,1f,true,0f,0f,guides=true)
        var changed=0
        for(y in 0 until 384)for(x in 0 until 384)if(plain.getPixel(x,y)!=guides.getPixel(x,y))changed++
        assertTrue("Actual height-guide pixels in the disk area",changed>100)
        plain.recycle();guides.recycle()
        val hd=animationFrame(g,map,true,true,90f,true,1.3f,true,.1f,-.1f,3,true,4f)
        assertEquals(1152,hd.width);assertEquals(1344,hd.height)
        for(y in 0 until hd.height step 4)for(x in 0 until hd.width step 4){val c=hd.getPixel(x,y);assertEquals(0,Color.green(c));assertEquals(0,Color.blue(c))}
        hd.recycle()
    }
}
