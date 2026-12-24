package org.marsevents

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.content.Context
import java.util.concurrent.Executors
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*
import java.io.File
import java.time.*

@Composable internal fun AnimationExport(start:Instant,red:Boolean,schematic:Boolean,rotation:Float,mirror:Boolean,zoom:Float,features:Boolean=false,panX:Float=0f,panY:Float=0f,magnetic:Boolean=false,guides:Boolean=false,exaggeration:Float=4f,moons:Boolean=false) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var mp4 by rememberSaveable{mutableStateOf(false)}
    var duration by rememberSaveable{mutableIntStateOf(24)}
    var pending by rememberSaveable{mutableStateOf<String?>(null)}
    var job by remember{mutableStateOf<Job?>(null)}
    var progress by remember{mutableFloatStateOf(0f)}
    var status by remember{mutableIntStateOf(0)}
    val saver=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
        val file=pending?.let{File(context.cacheDir,it)};pending=null
        val uri=if(result.resultCode==Activity.RESULT_OK)result.data?.data else null
        if(file!=null&&uri!=null)scope.launch {try {
            withContext(Dispatchers.IO){file.inputStream().use{input->checkNotNull(context.contentResolver.openOutputStream(uri,"wt")).use{input.copyTo(it)}}};status=R.string.export_saved
        }catch(e:CancellationException){throw e}catch(_:Exception){status=R.string.export_error}finally{file.delete()}}else file?.delete()
    }
    Text(stringResource(R.string.animation_export),style=MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.animation_note),style=MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(!mp4,{mp4=false},enabled=job==null,label={Text("GIF")})
        FilterChip(mp4,{mp4=true},enabled=job==null,label={Text("MP4")})
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(1,6,24,72,168).forEach{hours->FilterChip(duration==hours,{duration=hours},enabled=job==null,label={Text("${hours} h")})}}
    if(job!=null){LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth());TextButton(onClick={job?.cancel()}){Text(stringResource(R.string.cancel))}}
    MoreAction(stringResource(if(mp4)R.string.save_mp4 else R.string.save_animation),R.drawable.ic_download,enabled=job==null&&pending==null&&AstronomyEngine().supported(start.plusSeconds(duration*3600L)),onClick={
        job=scope.launch {
            status=0;progress=0f;var staged:File?=null
            try {
                staged=createAnimation(context,start,duration,red,schematic,rotation,mirror,zoom,features,panX,panY,mp4,magnetic,guides,exaggeration,moons){progress=it}
                pending=checkNotNull(staged).name
                saver.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(if(mp4)"video/mp4" else "image/gif").putExtra(Intent.EXTRA_TITLE,"MarsEvents-${start.toString().replace(':','-')}.${if(mp4)"mp4" else "gif"}"))
            }catch(e:CancellationException){staged?.delete();throw e}catch(_:Exception){staged?.delete();status=R.string.export_error}
            finally{job=null}
        }
    })
    if(status!=0)Text(stringResource(status))
}

/** A dedicated thread owns EGL throughout video generation, including coroutine resumption. */
internal suspend fun createAnimation(context:Context,start:Instant,duration:Int,red:Boolean,schematic:Boolean,rotation:Float,mirror:Boolean,zoom:Float,
    features:Boolean=false,panX:Float=0f,panY:Float=0f,mp4:Boolean=false,magnetic:Boolean=false,guides:Boolean=false,exaggeration:Float=4f,moons:Boolean=false,onProgress:(Float)->Unit={}):File {
    require(duration in 1..168&&zoom in .5f..4f)
    var allocated:File?=null
    try {return Executors.newSingleThreadExecutor().asCoroutineDispatcher().use {dispatcher->withContext(dispatcher) {
        val file=File.createTempFile("marsevents-animation-",if(mp4)".mp4" else ".gif",context.cacheDir).also{allocated=it}
        try {
            val map=if(magnetic)MagneticTexture.load() else if(schematic)null else MarsTexture.load(context);val science=MarsScience()
            val video=if(mp4)Mp4Writer(file,384,448) else null
            val output=if(!mp4)file.outputStream().buffered() else null
            val gif=output?.let{GifWriter(it,384,448,8)}
            try {
                for(i in 0 until 72) {
                    ensureActive();val time=start.plusMillis(duration*3_600_000L*i/71)
                    val g=(science.geometry(time) as? Calculation.Available)?.value ?: error("Outside geometry coverage")
                    val frame=animationFrame(g,map,red,schematic,rotation,mirror,zoom,features,panX,panY,guides=guides,exaggeration=exaggeration,moons=moons)
                    try {
                        if(video!=null)video.frame(frame,i) else {
                            val pixels=IntArray(384*448);frame.getPixels(pixels,0,384,0,0,384,448);checkNotNull(gif).frame(pixels)
                        }
                    }finally{frame.recycle()}
                    withContext(Dispatchers.Main){onProgress((i+1)/72f)}
                }
            }finally {try{video?.close()}finally{try{gif?.close()}finally{output?.close()}}}
            file
        }catch(e:Exception){file.delete();throw e}
    }}}catch(e:Exception){allocated?.delete();throw e}
}
internal fun animationFrame(g:MarsGeometry,map:MarsSurface?,red:Boolean,schematic:Boolean,rotation:Float,mirror:Boolean,zoom:Float,features:Boolean,panX:Float,panY:Float,scale:Int=1,guides:Boolean=false,exaggeration:Float=4f,moons:Boolean=false):Bitmap {
    require(scale in 1..4)
    val frame=Bitmap.createBitmap(384*scale,448*scale,Bitmap.Config.ARGB_8888);val canvas=Canvas(frame);canvas.drawColor(Color.BLACK);canvas.scale(scale.toFloat(),scale.toFloat())
    val disk=renderMarsBitmap(g,red,384*scale,map);val radius=153.6f
    canvas.save();canvas.clipRect(0,0,384,384);canvas.translate(panX*384,panY*384);canvas.rotate(rotation,192f,192f);canvas.scale(if(mirror)-zoom else zoom,zoom,192f,192f)
    canvas.drawBitmap(disk,null,RectF(192-radius,192-radius,192+radius,192+radius),Paint(Paint.FILTER_BITMAP_FLAG));disk.recycle()
    val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(red)Color.RED else Color.rgb(255,209,158);strokeWidth=1f;style=Paint.Style.STROKE}
    fun curve(points:List<Vec3>) {
        val path=Path();var open=false
        points.forEach{p->if(p.z>0){val x=192+p.x.toFloat()*radius;val y=192-p.y.toFloat()*radius;if(open)path.lineTo(x,y)else{path.moveTo(x,y);open=true}}else open=false}
        canvas.drawPath(path,ink)
    }
    if(schematic) {
        for(lon in 0 until 360 step 30)curve((-90..90 step 2).map{g.surface(it.toDouble(),lon.toDouble())})
        for(lat in -60..60 step 30)curve((0..360 step 2).map{g.surface(lat.toDouble(),it.toDouble())})
    }
    if(schematic)drawMeridianLabels(canvas,g,192f,192f,radius,red)
    val satellites=if(moons)moonOverlay(g) else null
    satellites?.let{drawMoonPoints(canvas,it,g,192f,192f,radius,red)}
    if(guides)HeightGuides.at(g,exaggeration.toDouble()).forEach{guide->
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=maxOf(1.2f,radius*(guide.thicknessKm/3396.19*exaggeration).toFloat());color=if(red)Color.RED else if(guide.heightKm==90)Color.rgb(255,184,107) else Color.rgb(120,255,170)}
        guide.points.zipWithNext().forEachIndexed{i,(a,b)->if(a!=null&&b!=null){pen.alpha=(255*guide.opacity[i]).toInt();canvas.drawLine(192+a.x.toFloat()*radius,192-a.y.toFloat()*radius,192+b.x.toFloat()*radius,192-b.y.toFloat()*radius,pen)}}
    }
    if(features)SurfaceFeatures.landmarks.forEachIndexed{i,f->
        val p=g.surface(f.latitude,f.longitudeWest)
        if(p.z>0){val x=192+p.x.toFloat()*radius;val y=192-p.y.toFloat()*radius
            canvas.drawCircle(x,y,9f,Paint().apply{color=Color.argb(190,0,0,0)})
            ink.style=Paint.Style.FILL;ink.textSize=12f;ink.textAlign=Paint.Align.CENTER
            canvas.drawText("${i+1}",x,y-(ink.ascent()+ink.descent())/2,ink)
        }
    }
    canvas.restore()
    satellites?.let{drawMoonInset(canvas,it,g,RectF(6f,6f,146f,106f),red)}
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(red)Color.RED else Color.WHITE;textSize=14f}
    canvas.drawText("MarsEvents · ${g.instant}",8f,405f,paint);paint.textSize=10f
    canvas.drawText(if(guides)"Illustrative heights 90/140/160 km · ${exaggeration}x" else if(g.source.contains("Planetary Events"))"Reference season ephemeris · illustrative disk" else "Astronomy Engine / IAU · illustrative disk",8f,422f,paint)
    if(map?.magnetic==true)canvas.drawText("Map: NASA MGS MAG/ER · Connerney et al. 2005",8f,438f,paint)
    else if(!schematic)canvas.drawText("Map: Solar System Scope / INOVE · CC BY 4.0",8f,438f,paint)
    return frame
}
