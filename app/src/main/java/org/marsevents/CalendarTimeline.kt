package org.marsevents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter

@Composable internal fun CalendarTimeline(nights:List<PlannedNight>,onTime:(Instant)->Unit) {
    val ordered=nights.filter{it.night!=null}.sortedBy{it.date}
    if(ordered.isEmpty())return
    val first=ordered.first().night!!.start;val end=ordered.last().night!!.end
    val span=Duration.between(first,end).toMillis().toDouble()
    var zoom by rememberSaveable{mutableFloatStateOf(1f)}
    val primary=MaterialTheme.colorScheme.primary;val secondary=MaterialTheme.colorScheme.onSurfaceVariant
    val description=stringResource(R.string.calendar_overview)
    Text(description,style=MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.calendar_overview_help),style=MaterialTheme.typography.bodySmall)
    Slider(zoom,{zoom=it},valueRange=1f..4f,modifier=Modifier.semantics{contentDescription=description})
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val chartWidth=maxOf(maxWidth,72.dp*ordered.size)*zoom
        val scroll=rememberScrollState()
        val viewport=maxWidth
        Row(Modifier.horizontalScroll(scroll)) {
            Canvas(Modifier.width(chartWidth).height(190.dp).semantics{contentDescription=description}.pointerInput(first,end){
                detectTapGestures {point->onTime(first.plusMillis((span*(point.x/size.width).coerceIn(0f,1f)).toLong()).coerceAtMost(end.minusMillis(1)))}
            }) {
                val top=28.dp.toPx();val bottom=size.height-32.dp.toPx()
                fun x(t:Instant)=((t.toEpochMilli()-first.toEpochMilli())/span*size.width).toFloat()
                fun y(a:Double)=top+((90-a)/180*(bottom-top)).toFloat()
                val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=secondary.toArgb();textSize=10.dp.toPx()}
                val formatter=DateTimeFormatter.ofPattern("dd MMM")
                for(day in ordered) {
                    if(x(day.night!!.end)<scroll.value||x(day.night.start)>scroll.value+viewport.toPx())continue
                    val start=day.night!!.start
                    drawLine(secondary.copy(alpha=.3f),Offset(x(start),top),Offset(x(start),size.height),1.dp.toPx())
                    drawContext.canvas.nativeCanvas.drawText(day.date.format(formatter),x(start)+4.dp.toPx(),17.dp.toPx(),paint)
                    day.samples.zipWithNext().forEach{(a,b)->
                        a.sunAltitude?.let{sun->if(sun<0)drawRect(primary.copy(alpha=if(sun< -18).18f else .07f),Offset(x(a.instant),top),Size(x(b.instant)-x(a.instant),bottom-top))}
                    }
                    fun line(mars:Boolean) {
                        val path=Path();var open=false
                        day.samples.forEach{s->val a=if(mars)s.marsAltitude else s.sunAltitude
                            if(a==null)open=false else {if(open)path.lineTo(x(s.instant),y(a))else{path.moveTo(x(s.instant),y(a));open=true}}}
                        drawPath(path,if(mars)primary else secondary,style=Stroke(if(mars)2.dp.toPx() else 1.dp.toPx()))
                    }
                    line(true);line(false)
                    day.windows.forEach{w->drawRect(primary,Offset(x(w.start),size.height-17.dp.toPx()),Size((x(w.end)-x(w.start)).coerceAtLeast(1f),8.dp.toPx()))}
                }
                drawLine(secondary.copy(alpha=.4f),Offset(0f,y(0.0)),Offset(size.width,y(0.0)),1.dp.toPx())
            }
        }
    }
}
