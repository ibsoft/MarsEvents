package org.marsevents.core

import java.io.OutputStream
import java.io.ByteArrayOutputStream

/** Original GIF89a writer, fixed RGB332 palette, literal LZW codes with early dictionary clears.
 * Intentionally trades compression ratio for a small auditable encoder. No third-party encoder code. */
class GifWriter(private val output:OutputStream,private val width:Int,private val height:Int,private val delayCentiseconds:Int=8):AutoCloseable {
    private var closed=false
    init {
        require(width in 1..2048&&height in 1..2048&&delayCentiseconds in 1..65535)
        output.write("GIF89a".toByteArray(Charsets.US_ASCII));word(width);word(height);output.write(byteArrayOf(0xf7.toByte(),0,0))
        for(i in 0..255){output.write(((i shr 5) and 7)*255/7);output.write(((i shr 2) and 7)*255/7);output.write((i and 3)*255/3)}
        output.write(byteArrayOf(0x21,0xff.toByte(),11));output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII));output.write(byteArrayOf(3,1,0,0,0))
    }
    private fun word(n:Int){output.write(n and 255);output.write((n shr 8) and 255)}
    fun frame(argb:IntArray) {
        check(!closed);require(argb.size==width*height)
        output.write(byteArrayOf(0x21,0xf9.toByte(),4,4));word(delayCentiseconds);output.write(byteArrayOf(0,0))
        output.write(0x2c);word(0);word(0);word(width);word(height);output.write(0);output.write(8)
        val data=ByteArrayOutputStream();var bits=0;var count=0
        fun code(n:Int){bits=bits or(n shl count);count+=9;while(count>=8){data.write(bits and 255);bits=bits ushr 8;count-=8}}
        code(256);var literals=0
        for(c in argb){if(literals==200){code(256);literals=0};val index=(((c ushr 16)and 255)*7+127)/255*32+(((c ushr 8)and 255)*7+127)/255*4+((c and 255)*3+127)/255;code(index);literals++}
        code(257);if(count>0)data.write(bits and 255)
        val bytes=data.toByteArray();var offset=0
        while(offset<bytes.size){val n=minOf(255,bytes.size-offset);output.write(n);output.write(bytes,offset,n);offset+=n};output.write(0)
    }
    override fun close(){if(!closed){output.write(0x3b);output.flush();closed=true}}
}
