package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.io.*
import javax.imageio.ImageIO

class GifWriterTest {
    @Test fun independentJdkDecoderReadsEveryFrameAcrossDictionaryResets() {
        val out=ByteArrayOutputStream()
        GifWriter(out,40,30,10).use {writer->
            writer.frame(IntArray(1200){if(it%2==0)0xffff0000.toInt() else 0xff00ff00.toInt()})
            writer.frame(IntArray(1200){0xff0000ff.toInt()})
        }
        ImageIO.createImageInputStream(ByteArrayInputStream(out.toByteArray())).use {input->
            val reader=ImageIO.getImageReadersByFormatName("gif").next();reader.input=input
            try {
                assertEquals(2,reader.getNumImages(true))
                val first=reader.read(0);val second=reader.read(1)
                for(y in 0 until 30)for(x in 0 until 40) {
                    assertEquals(if(x%2==0)0xffff0000.toInt() else 0xff00ff00.toInt(),first.getRGB(x,y))
                    assertEquals(0xff0000ff.toInt(),second.getRGB(x,y))
                }
            }finally{reader.dispose()}
        }
    }
}
