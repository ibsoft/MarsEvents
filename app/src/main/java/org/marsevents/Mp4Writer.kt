package org.marsevents

import android.graphics.Bitmap
import android.media.*
import android.opengl.*
import android.view.Surface
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Original surface-input AVC writer. All calls must run on the same thread. */
internal class Mp4Writer(file:File,private val width:Int,private val height:Int):Closeable {
    private var codec:MediaCodec?=null
    private var muxer:MediaMuxer?=null
    private var input:Surface?=null
    private var display:EGLDisplay=EGL14.EGL_NO_DISPLAY
    private var context:EGLContext=EGL14.EGL_NO_CONTEXT
    private var surface:EGLSurface=EGL14.EGL_NO_SURFACE
    private var program=0
    private var texture=0
    private var track=-1
    private var started=false
    private var closed=false
    private val info=MediaCodec.BufferInfo()
    private val vertices=ByteBuffer.allocateDirect(16*4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f,-1f,0f,1f, 1f,-1f,1f,1f, -1f,1f,0f,0f, 1f,1f,1f,0f));position(0)
    }
    init {
        try {
            val format=MediaFormat.createVideoFormat("video/avc",width,height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE,2_000_000);setInteger(MediaFormat.KEY_FRAME_RATE,25);setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1)
            }
            codec=MediaCodec.createEncoderByType("video/avc").also{it.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)}
            input=checkNotNull(codec).createInputSurface();checkNotNull(codec).start()
            muxer=MediaMuxer(file.absolutePath,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            check(display!=EGL14.EGL_NO_DISPLAY)
            val versions=IntArray(2);check(EGL14.eglInitialize(display,versions,0,versions,1))
            val configs=arrayOfNulls<EGLConfig>(1);val count=IntArray(1)
            check(EGL14.eglChooseConfig(display,intArrayOf(EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT,0x3142,1,EGL14.EGL_NONE),0,configs,0,1,count,0)&&count[0]>0)
            val config=checkNotNull(configs[0])
            context=EGL14.eglCreateContext(display,config,EGL14.EGL_NO_CONTEXT,intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE),0)
            check(context!=EGL14.EGL_NO_CONTEXT)
            surface=EGL14.eglCreateWindowSurface(display,config,input,intArrayOf(EGL14.EGL_NONE),0)
            check(surface!=EGL14.EGL_NO_SURFACE);check(EGL14.eglMakeCurrent(display,surface,surface,context))
            fun shader(type:Int,source:String):Int {
                val id=GLES20.glCreateShader(type);GLES20.glShaderSource(id,source);GLES20.glCompileShader(id)
                val status=IntArray(1);GLES20.glGetShaderiv(id,GLES20.GL_COMPILE_STATUS,status,0)
                if(status[0]==0){val error=GLES20.glGetShaderInfoLog(id);GLES20.glDeleteShader(id);error(error)}
                return id
            }
            val vertex=shader(GLES20.GL_VERTEX_SHADER,"attribute vec2 p; attribute vec2 uv; varying vec2 tex; void main(){ gl_Position=vec4(p,0.0,1.0); tex=uv; }")
            val fragment=shader(GLES20.GL_FRAGMENT_SHADER,"precision mediump float; uniform sampler2D image; varying vec2 tex; void main(){ gl_FragColor=texture2D(image,tex); }")
            program=GLES20.glCreateProgram();GLES20.glAttachShader(program,vertex);GLES20.glAttachShader(program,fragment);GLES20.glLinkProgram(program)
            GLES20.glDeleteShader(vertex);GLES20.glDeleteShader(fragment)
            val status=IntArray(1);GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,status,0);check(status[0]!=0)
            val ids=IntArray(1);GLES20.glGenTextures(1,ids,0);texture=ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,texture)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE)
        }catch(e:Exception){release();throw e}
    }
    fun frame(bitmap:Bitmap,index:Int) {
        check(!closed);require(bitmap.width==width&&bitmap.height==height&&index>=0)
        drain(false)
        GLES20.glViewport(0,0,width,height);GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,texture)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,bitmap,0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program,"image"),0)
        val p=GLES20.glGetAttribLocation(program,"p");val uv=GLES20.glGetAttribLocation(program,"uv")
        vertices.position(0);GLES20.glVertexAttribPointer(p,2,GLES20.GL_FLOAT,false,16,vertices);GLES20.glEnableVertexAttribArray(p)
        vertices.position(2);GLES20.glVertexAttribPointer(uv,2,GLES20.GL_FLOAT,false,16,vertices);GLES20.glEnableVertexAttribArray(uv)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);check(GLES20.glGetError()==GLES20.GL_NO_ERROR)
        check(EGLExt.eglPresentationTimeANDROID(display,surface,index*80_000_000L))
        check(EGL14.eglSwapBuffers(display,surface))
    }
    private fun drain(end:Boolean) {
        val encoder=checkNotNull(codec);val output=checkNotNull(muxer)
        val deadline=System.nanoTime()+10_000_000_000L
        while(true) {
            val index=encoder.dequeueOutputBuffer(info,if(end)10_000L else 0L)
            when {
                index==MediaCodec.INFO_TRY_AGAIN_LATER->{if(!end)return;check(System.nanoTime()<deadline){"Video encoder did not finish"}}
                index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED->{check(!started);track=output.addTrack(encoder.outputFormat);output.start();started=true}
                index>=0->{
                    val buffer=checkNotNull(encoder.getOutputBuffer(index))
                    try {
                        if(info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG!=0)info.size=0
                        if(info.size>0){check(started);buffer.position(info.offset);buffer.limit(info.offset+info.size);output.writeSampleData(track,buffer,info)}
                    }finally {encoder.releaseOutputBuffer(index,false)}
                    if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0)return
                }
            }
        }
    }
    override fun close() {
        if(closed)return
        try {checkNotNull(codec).signalEndOfInputStream();drain(true);if(started){checkNotNull(muxer).stop();started=false}}finally{release()}
    }
    private fun release() {
        if(closed)return;closed=true
        if(display!=EGL14.EGL_NO_DISPLAY) {
            if(context!=EGL14.EGL_NO_CONTEXT&&surface!=EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(display,surface,surface,context)
                if(texture!=0)GLES20.glDeleteTextures(1,intArrayOf(texture),0)
                if(program!=0)GLES20.glDeleteProgram(program)
            }
            EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT)
            if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface)
            if(context!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,context)
            EGL14.eglReleaseThread();EGL14.eglTerminate(display)
        }
        runCatching{codec?.stop()};runCatching{codec?.release()};input?.release()
        if(started)runCatching{muxer?.stop()};runCatching{muxer?.release()}
    }
}
