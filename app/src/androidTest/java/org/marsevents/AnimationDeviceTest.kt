package org.marsevents

import android.graphics.*
import android.media.*
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.nio.ByteBuffer
import java.time.Instant

class AnimationDeviceTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val instant=Instant.parse("2025-01-15T20:00:00Z")
    @Test fun mp4EncoderPreservesOrientationAndDecodes() {
        val file=File(context.cacheDir,"synthetic-video-test.mp4")
        try {
            Mp4Writer(file,128,128).use {writer->
                repeat(12){i->
                    val b=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888)
                    val c=Canvas(b);c.drawColor(Color.BLUE);c.drawRect(0f,0f,128f,64f,Paint().apply{color=Color.RED})
                    writer.frame(b,i);b.recycle()
                }
            }
            MediaMetadataRetriever().use {reader->
                reader.setDataSource(file.absolutePath)
                assertEquals("128",reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH))
                val b=checkNotNull(reader.getFrameAtTime(0))
                assertTrue(Color.red(b.getPixel(64,20))>Color.blue(b.getPixel(64,20)))
                assertTrue(Color.blue(b.getPixel(64,108))>Color.red(b.getPixel(64,108)));b.recycle()
            }
            val extractor=MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath);assertEquals(1,extractor.trackCount);extractor.selectTrack(0)
                var frames=0;var last=-1L
                val bytes=ByteBuffer.allocate(1_048_576)
                while(extractor.readSampleData(bytes,0)>=0){assertTrue(extractor.sampleTime>last);last=extractor.sampleTime;frames++;extractor.advance()}
                assertEquals(12,frames);assertEquals(880_000L,last)
            }finally{extractor.release()}
        }finally{file.delete()}
    }
    @Test fun actualMarsGifAndMp4ContainAllFramesAndCancelCleansUp()=runBlocking {
        for(video in listOf(false,true)) {
            val file=createAnimation(context,instant,1,false,true,90f,true,1.2f,true,.1f,0f,video)
            try {
                assertTrue(file.length()>1000)
                if(video)MediaMetadataRetriever().use {reader->
                    reader.setDataSource(file.absolutePath)
                    assertEquals("384",reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH))
                    assertNotNull(reader.getFrameAtTime(1_000_000))
                } else {
                    @Suppress("DEPRECATION") val movie=Movie.decodeFile(file.absolutePath)
                    assertNotNull(movie);assertEquals(384,movie.width());assertEquals(448,movie.height());assertEquals(5760,movie.duration())
                }
            }finally{file.delete()}
        }
        val before=context.cacheDir.listFiles()!!.map{it.name}.toSet()
        try {
            createAnimation(context,instant,1,false,true,0f,false,1f){if(it>.05f)throw CancellationException("Synthetic cancellation test")}
            fail("Expected cancellation")
        }catch(_:CancellationException){}
        assertEquals(before,context.cacheDir.listFiles()!!.map{it.name}.toSet())
    }
}
