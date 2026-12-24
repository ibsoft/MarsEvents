package org.marsevents

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.marsevents.core.*
import java.time.*
import kotlin.math.*

@OptIn(ExperimentalFoundationApi::class)
@Composable fun MarsScreen(data:ScreenData,site:Site,instant:Instant,utc:Boolean,red:Boolean,playing:Boolean,speed:Long,
    minAltitude:Double,maxSun:Double,onTime:(Instant)->Unit,onPlay:()->Unit,onPause:()->Unit,onSpeed:(Long)->Unit,onRange:(Instant,Instant)->Unit) {
    val context=LocalContext.current
    var section by rememberSaveable {mutableIntStateOf(0)}
    var zoom by rememberSaveable {mutableFloatStateOf(1f)}
    var rotation by rememberSaveable {mutableFloatStateOf(0f)}
    var panX by rememberSaveable {mutableFloatStateOf(0f)}
    var panY by rememberSaveable {mutableFloatStateOf(0f)}
    var mirror by rememberSaveable {mutableStateOf(false)}
    var full by rememberSaveable {mutableStateOf(false)}
    var features by rememberSaveable {mutableStateOf(false)}
    var guides by rememberSaveable {mutableStateOf(false)}
    var exaggeration by rememberSaveable {mutableFloatStateOf(4f)}
    var magnetic by rememberSaveable {mutableStateOf(false)}
    var moons by rememberSaveable {mutableStateOf(true)}
    var schematic by rememberSaveable {mutableStateOf(false)}
    val geometry=(data.geometry as? Calculation.Available)?.value
    val night=(data.night as? Calculation.Available)?.value
    var rangeDays by rememberSaveable {mutableIntStateOf(1)}
    var rangeAnchor by rememberSaveable(site.id) {mutableStateOf<String?>(null)}
    val rangeStart=rangeAnchor?.let{Instant.parse(it)} ?: night?.start
    val rangeEnd=rangeStart?.atZone(site.zone)?.plusDays(rangeDays.toLong())?.toInstant()
    LaunchedEffect(night?.start,playing,rangeDays) {
        if(night!=null&&!playing&&(rangeStart==null||rangeEnd==null||instant<rangeStart||instant>=rangeEnd))rangeAnchor=night.start.toString()
    }
    LaunchedEffect(rangeStart,rangeEnd) {if(rangeStart!=null&&rangeEnd!=null)onRange(rangeStart,rangeEnd)}
    LazyColumn(contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {Text(stringResource(R.string.mars),style=MaterialTheme.typography.headlineMedium)}
        if(geometry!=null) {
            stickyHeader {Surface(color=MaterialTheme.colorScheme.background) {Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(R.string.disk_section,R.string.surface_section,R.string.magnetic_section,R.string.moons_section,R.string.media_section,R.string.campaign_section).forEachIndexed{i,label->
                    FilterChip(section==i,{section=i},label={Text(stringResource(label))},leadingIcon={Icon(painterResource(listOf(R.drawable.nav_mars,R.drawable.ic_eye,R.drawable.ic_chart,R.drawable.ic_orbit,R.drawable.ic_download,R.drawable.ic_sun)[i]),null,Modifier.size(16.dp))})
                }
            }}}
            if(section==5) item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {CampaignView(site,instant,red,onTime)}}
            if(section==0) {
            item {MarsDisk(geometry,red,zoom,rotation,mirror,{zoom=(zoom*it).coerceIn(0.5f,4f)},Modifier.fillMaxWidth().height(300.dp),showGrid=schematic,showFeatures=features,pan=Offset(panX,panY),onPan={panX=(panX+it.x).coerceIn(-1.5f,1.5f);panY=(panY+it.y).coerceIn(-1.5f,1.5f)},magnetic=magnetic,guides=guides,exaggeration=exaggeration,moons=moons)}
            item {FilterChip(moons,{moons=!moons},label={Text("Phobos & Deimos · orbit overview")})}
            if(moons)item {Text("P: Phobos · D: Deimos. Grey indicates an approximate cylindrical shadow; hollow points are behind Mars. JPL positions: 2026–2027.",style=MaterialTheme.typography.bodySmall)}
            item {FilterChip(schematic,{schematic=!schematic},label={Text(stringResource(R.string.schematic_mode))})}
            item {FilterChip(magnetic,{magnetic=!magnetic},label={Text(stringResource(R.string.magnetic_map))})}
            item {FilterChip(guides,{guides=!guides},label={Text(stringResource(R.string.height_guides))})}
            if(guides)item {
                Text(stringResource(R.string.height_guide_note,number(exaggeration.toDouble(),1)),style=MaterialTheme.typography.bodySmall)
                Slider(exaggeration,{exaggeration=it},valueRange=1f..8f)
            }
            item {FilterChip(features,{features=!features},label={Text(stringResource(R.string.surface_features))})}
            item {Text(stringResource(if(magnetic)R.string.magnetic_note else if(schematic)R.string.schematic_note else R.string.map_note),style=MaterialTheme.typography.bodySmall)}
            item {Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilledTonalButton(onClick=onPlay){Icon(painterResource(if(playing)R.drawable.ic_pause else R.drawable.ic_play),null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text(stringResource(if(playing)R.string.pause else R.string.play))}
                TextButton(onClick={onPause();rangeStart?.let{onTime(it)}}){Text(stringResource(R.string.stop))}
                listOf(1L,60L,600L,3600L,21600L).forEach {v->FilterChip(selected=speed==v,onClick={onSpeed(v)},label={Text("${v}×")},modifier=Modifier.padding(3.dp))}
            }}
            item {Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(1,3,7).forEach {days->FilterChip(rangeDays==days,{onPause();rangeDays=days;rangeAnchor=night?.start?.toString()},label={Text("$days night${if(days==1)"" else "s"}")})}}}
            if(rangeStart!=null&&rangeEnd!=null) item {
                Text("${displayTime(rangeStart,site,utc)} → ${displayTime(rangeEnd,site,utc)}",style=MaterialTheme.typography.bodySmall)
                val duration=Duration.between(rangeStart,rangeEnd).toMillis().toFloat()
                val fraction=(Duration.between(rangeStart,instant).toMillis()/duration).coerceIn(0f,1f)
                Slider(fraction,{onPause();onTime(rangeStart.plusMillis((it*duration).toLong()))},modifier=Modifier.semantics{contentDescription="UTC"})
                Row {TextButton(onClick={onPause();onTime(instant.atZone(site.zone).minusDays(1).toInstant())}){Text(stringResource(R.string.previous_night))}
                    TextButton(onClick={onPause();onTime(instant.atZone(site.zone).plusDays(1).toInstant())}){Text(stringResource(R.string.next_night))}}
            }
            item {Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick={rotation=(rotation+90)%360}){Text(stringResource(R.string.rotate))}
                FilterChip(mirror,{mirror=!mirror},label={Text(stringResource(R.string.mirror))})
                TextButton(onClick={zoom=1f;rotation=0f;mirror=false;panX=0f;panY=0f}){Text(stringResource(R.string.reset_view))}
                TextButton(onClick={full=true}){Icon(painterResource(R.drawable.ic_expand),null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(stringResource(R.string.fullscreen))}
            }}
            item {Text(stringResource(R.string.zoom,number(zoom.toDouble(),1)));Slider(zoom,{zoom=it},valueRange=0.5f..4f)}
            item {Text(stringResource(R.string.disk_metrics,number(geometry.diameterArcsec,2),number(geometry.illuminatedFraction*100,1)),style=MaterialTheme.typography.titleMedium)}
            item {Text(stringResource(R.string.orientation_metrics,number(geometry.centralMeridianWest,1),number(geometry.poleAngle,1),number(geometry.subObserverLatitude,1)))}
            item {Text(stringResource(R.string.phase_metrics,number(geometry.phaseAngle,1),number(geometry.distanceAu,3)))}
            item {Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.mars_details),style=MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.season_metrics,number(geometry.solarLongitude,2),number(geometry.subSolarLatitude,2)))
                Text(stringResource(R.string.brightness_metrics,number(geometry.magnitude,2),number(geometry.heliocentricDistanceAu,4)))
                Text(stringResource(R.string.terminator_metrics,number(geometry.morningEquatorialTerminatorWest,2),number(geometry.eveningEquatorialTerminatorWest,2)))
                Text(stringResource(R.string.phase_defect,number(geometry.phaseDefectArcsec,3)))
                data.positions.find {it.target==org.marsevents.core.Target.MARS}?.let {p->
                    Text(stringResource(R.string.equatorial_metrics,number(p.rightAscensionHours,5),number(p.declination,4)))
                }
                Text("Local solar time at disk centre: ${number(geometry.localSolarTimeHours,2)} h · ${if(geometry.localSolarTimeHours>12)"evening terminator" else "morning terminator"}")
                geometry.geocentricRightAscensionHours?.let{Text("Geocentric RA ${number(it,5)} h · Dec ${number(geometry.geocentricDeclination ?: 0.0,4)}°")}
                Text(geometry.source,style=MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.season_model_note),style=MaterialTheme.typography.bodySmall)
                if(TimeScales.extrapolated(instant)) Text(stringResource(R.string.leap_extrapolated),color=MaterialTheme.colorScheme.error)
            }}}
            item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {DispersionView(data.positions.find{it.target==org.marsevents.core.Target.MARS}?.altitude,instant)}}
            }
            if(section==4) {
            item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {ShareObservation(instant,site)}}
            item {FileExport(stringResource(R.string.save_current_view),"MarsEvents-view-${instant.toString().replace(':','-')}.png","image/png"){
                val frame=animationFrame(geometry,if(magnetic)MagneticTexture.load() else if(schematic)null else MarsTexture.load(context),red,schematic,rotation,mirror,zoom,features,panX,panY,3,guides,exaggeration,moons)
                try{java.io.ByteArrayOutputStream().use{out->check(frame.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}finally{frame.recycle()}
            }}
            item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {AnimationExport(instant,red,schematic,rotation,mirror,zoom,features,panX,panY,magnetic,guides,exaggeration,moons)}}
            }
            if(section==1)item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {SurfaceView(geometry,data.samples,site,utc,minAltitude,maxSun,onTime)}}
            if(section==2) {
                item {MarsDisk(geometry,red,1f,0f,false,{},Modifier.fillMaxWidth().height(280.dp),showGrid=false,magnetic=true)}
                item {Text(stringResource(R.string.magnetic_note),style=MaterialTheme.typography.bodySmall)}
                item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {MagneticView(geometry,data.samples,site,utc,minAltitude,maxSun)}}
            }
            if(section==3)item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {MoonsView(instant,night,site,utc,minAltitude,maxSun,onTime)}}
            if(section==0)item {AltitudePlot(data.samples,instant)}
            item {Text(stringResource(R.string.geometry_note),style=MaterialTheme.typography.bodySmall)}
        }else item{Text(stringResource(R.string.out_of_coverage))}
    }
    if(full&&geometry!=null) Dialog(onDismissRequest={full=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize()) {Column(Modifier.systemBarsPadding()) {
            Text(displayTime(instant,site,utc),Modifier.padding(16.dp))
            MarsDisk(geometry,red,zoom,rotation,mirror,{zoom=(zoom*it).coerceIn(.5f,4f)},Modifier.weight(1f).fillMaxWidth(),showGrid=schematic,showFeatures=features,pan=Offset(panX,panY),onPan={panX=(panX+it.x).coerceIn(-1.5f,1.5f);panY=(panY+it.y).coerceIn(-1.5f,1.5f)},magnetic=magnetic,guides=guides,exaggeration=exaggeration,moons=moons)
            TextButton(onClick={full=false}){Text(stringResource(R.string.close))}
        }}
    }
}

@Composable internal fun MarsDisk(g:MarsGeometry,red:Boolean,zoom:Float,rotation:Float,mirror:Boolean,onZoom:(Float)->Unit,modifier:Modifier,showGrid:Boolean=true,showFeatures:Boolean=false,pan:Offset=Offset.Zero,onPan:((Offset)->Unit)?=null,magnetic:Boolean=false,guides:Boolean=false,exaggeration:Float=4f,moons:Boolean=false) {
    val zoomCallback by rememberUpdatedState(onZoom)
    val panCallback by rememberUpdatedState(onPan)
    val context=LocalContext.current
    val image by produceState<ImageBitmap?>(null,g,red,showGrid,magnetic) {
        value=withContext(Dispatchers.Default) {
            renderMarsBitmap(g,red,384,if(magnetic)MagneticTexture.load() else if(showGrid)null else MarsTexture.load(context)).asImageBitmap()
        }
    }
    val satelliteData by produceState<MoonOverlayData?>(null,g,moons) { value=if(moons)withContext(Dispatchers.Default){moonOverlay(g)} else null }
    val lineColor=MaterialTheme.colorScheme.onSurface.copy(alpha=.45f)
    val label=stringResource(R.string.disk_description)
    Canvas(modifier.clipToBounds().semantics {contentDescription=label}.pointerInput(onPan!=null){if(onPan!=null)detectTransformGestures{_,p,z,_->zoomCallback(z);panCallback?.invoke(Offset(p.x/size.width,p.y/size.height))}}) {
        val radius=min(size.width,size.height)*.40f*zoom
        withTransform({translate(pan.x*size.width,pan.y*size.height);rotate(rotation,center);scale(if(mirror)-1f else 1f,1f,center)}) {
            image?.let{drawImage(it,dstOffset=IntOffset((center.x-radius).toInt(),(center.y-radius).toInt()),dstSize=IntSize((2*radius).toInt(),(2*radius).toInt()),filterQuality=FilterQuality.High)}
            fun curve(points:List<Vec3>) {
                val path=Path();var open=false
                points.forEach {p->if(p.z>0){val x=center.x+p.x.toFloat()*radius;val y=center.y-p.y.toFloat()*radius;if(open)path.lineTo(x,y)else{path.moveTo(x,y);open=true}}else open=false}
                drawPath(path,lineColor,style=Stroke(1.dp.toPx()))
            }
            if(showGrid) for(lon in 0 until 360 step 30)curve((-90..90 step 2).map{g.surface(it.toDouble(),lon.toDouble())})
            if(showGrid) for(lat in -60..60 step 30)curve((0..360 step 2).map{g.surface(lat.toDouble(),it.toDouble())})
            if(showGrid)drawMeridianLabels(drawContext.canvas.nativeCanvas,g,center.x,center.y,radius,red)
            satelliteData?.let{drawMoonPoints(drawContext.canvas.nativeCanvas,it,g,center.x,center.y,radius,red)}
            if(guides)HeightGuides.at(g,exaggeration.toDouble()).forEach{guide->
                val color=if(red)Color.Red else if(guide.heightKm==90)Color(0xFFFFB86B) else Color(0xFF78FFAA)
                val width=maxOf(1.2.dp.toPx(),radius*(guide.thicknessKm/3396.19*exaggeration).toFloat())
                guide.points.zipWithNext().forEachIndexed{i,(a,b)->if(a!=null&&b!=null)drawLine(color.copy(alpha=guide.opacity[i]),Offset(center.x+a.x.toFloat()*radius,center.y-a.y.toFloat()*radius),Offset(center.x+b.x.toFloat()*radius,center.y-b.y.toFloat()*radius),strokeWidth=width)}
            }
            if(showFeatures) SurfaceFeatures.landmarks.forEachIndexed {i,f->
                val point=g.surface(f.latitude,f.longitudeWest)
                if(point.z>0) {
                    val p=Offset(center.x+point.x.toFloat()*radius,center.y-point.y.toFloat()*radius)
                    drawCircle(Color.Black.copy(alpha=.65f),10.dp.toPx(),p)
                    val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color=lineColor.copy(alpha=1f).toArgb();textSize=13.dp.toPx();textAlign=android.graphics.Paint.Align.CENTER
                    }
                    drawContext.canvas.nativeCanvas.drawText("${i+1}",p.x,p.y-(paint.ascent()+paint.descent())/2,paint)
                }
            }
        }
        satelliteData?.let {d->val c=drawContext.canvas.nativeCanvas;val unit=(size.width/384f).coerceAtLeast(.6f);c.save();c.scale(unit,unit);drawMoonInset(c,d,g,android.graphics.RectF(6f,6f,146f,106f),red);c.restore()}
    }
}

@Composable fun AltitudePlot(samples:List<SkySample>,instant:Instant) {
    if(samples.size<2)return
    var picked by remember(samples){mutableIntStateOf(-1)}
    val selected=if(picked>=0)picked.coerceIn(samples.indices) else samples.indices.minBy{abs(Duration.between(samples[it].instant,instant).seconds)}
    val sample=samples[selected]
    val primary=MaterialTheme.colorScheme.primary;val secondary=MaterialTheme.colorScheme.onSurfaceVariant
    val description=stringResource(R.string.altitude_plot_description)
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Text(stringResource(R.string.altitude_plot_title),style=MaterialTheme.typography.titleMedium)
    Canvas(Modifier.fillMaxWidth().height(200.dp).semantics{contentDescription=description}.pointerInput(samples){
        detectTapGestures {point->
            val left=40.dp.toPx();val width=(size.width-left-8.dp.toPx()).coerceAtLeast(1f)
            picked=(((point.x-left)/width).coerceIn(0f,1f)*(samples.size-1)).roundToInt()
        }
    }) {
        val left=40.dp.toPx();val right=size.width-8.dp.toPx();val top=12.dp.toPx();val bottom=size.height-26.dp.toPx()
        val first=samples.first().instant.toEpochMilli();val length=(samples.last().instant.toEpochMilli()-first).toFloat()
        fun x(t:Instant)=left+(t.toEpochMilli()-first)/length*(right-left)
        fun y(a:Double)=top+((90-a)/180*(bottom-top)).toFloat()
        samples.zipWithNext().forEach{(a,b)->
            val sun=a.sunAltitude
            if(sun!=null&&sun<0)drawRect(primary.copy(alpha=when{sun<=-18->.18f;sun<=-12->.12f;sun<=-6->.08f;else->.04f}),Offset(x(a.instant),top),androidx.compose.ui.geometry.Size(x(b.instant)-x(a.instant),bottom-top))
        }
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=secondary.toArgb();textSize=10.dp.toPx()}
        for(alt in listOf(-90,-45,0,45,90)) {
            drawLine(secondary.copy(alpha=if(alt==0).6f else .2f),Offset(left,y(alt.toDouble())),Offset(right,y(alt.toDouble())),1.dp.toPx())
            paint.textAlign=android.graphics.Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText("$alt°",left-5.dp.toPx(),y(alt.toDouble())-paint.ascent()/2,paint)
        }
        val formatter=java.time.format.DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC)
        for(i in 0..4) {
            val t=samples.first().instant.plusMillis((length*i/4).toLong());val xx=x(t)
            paint.textAlign=when(i){0->android.graphics.Paint.Align.LEFT;4->android.graphics.Paint.Align.RIGHT;else->android.graphics.Paint.Align.CENTER}
            drawContext.canvas.nativeCanvas.drawText(formatter.format(t),xx,size.height-4.dp.toPx(),paint)
        }
        fun line(value:(SkySample)->Double?,color:Color) {
            val path=Path();var open=false
            samples.forEach{s->val a=value(s);if(a==null){open=false}else {if(open)path.lineTo(x(s.instant),y(a))else{path.moveTo(x(s.instant),y(a));open=true}}}
            drawPath(path,color,style=Stroke(2.dp.toPx()))
        }
        line({it.marsAltitude},primary);line({it.sunAltitude},secondary)
        drawLine(primary,Offset(x(sample.instant),top),Offset(x(sample.instant),bottom),1.dp.toPx())
        sample.marsAltitude?.let{drawCircle(primary,4.dp.toPx(),Offset(x(sample.instant),y(it)))}
    }
    Slider(selected.toFloat(),{picked=it.roundToInt()},valueRange=0f..samples.lastIndex.toFloat(),modifier=Modifier.semantics{contentDescription=description})
    Text("${sample.instant} · "+stringResource(R.string.mars)+" ${sample.marsAltitude?.let{number(it,1)} ?: "—"}° · "+stringResource(R.string.sun)+" ${sample.sunAltitude?.let{number(it,1)} ?: "—"}°",style=MaterialTheme.typography.bodySmall)
    Text(stringResource(R.string.altitude_plot_legend),style=MaterialTheme.typography.bodySmall)
    Text(stringResource(R.string.plot_night_note),style=MaterialTheme.typography.bodySmall)
    }
}
