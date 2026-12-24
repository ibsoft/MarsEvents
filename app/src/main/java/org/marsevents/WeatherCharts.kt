package org.marsevents

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import org.marsevents.core.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

@Composable internal fun WeatherCharts(forecast:WeatherForecast,site:Site,instant:Instant,utc:Boolean,red:Boolean,level:Int,onTime:(Instant)->Unit) {
    val zone=if(utc)ZoneOffset.UTC else site.zone
    val days=remember(forecast,zone){forecast.hours.groupBy{it.instant.atZone(zone).toLocalDate()}.toSortedMap()}
    var date by rememberSaveable(forecast.fetched,zone.id){mutableStateOf(instant.atZone(zone).toLocalDate().let{if(it in days)it else days.firstKey()}.toString())}
    val chosen=LocalDate.parse(date);val hours=days[chosen].orEmpty()
    var index by rememberSaveable(date){mutableIntStateOf(hours.indexOfFirst{instant>=it.instant&&instant<it.instant.plusSeconds(3600)}.coerceAtLeast(0))}
    val hour=hours.getOrNull(index) ?: return
    Text(AppText.get(R.string.ui_113),style=MaterialTheme.typography.titleLarge)
    Text("${days.firstKey()} – ${days.lastKey()} · ${zone.id}",style=MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        TextButton(enabled=chosen>days.firstKey(),onClick={date=days.keys.last{it<chosen}.toString()}){Text(AppText.get(R.string.ui_114))}
        Text(chosen.toString(),Modifier.padding(top=12.dp))
        TextButton(enabled=chosen<days.lastKey(),onClick={date=days.keys.first{it>chosen}.toString()}){Text(AppText.get(R.string.ui_115))}
    }
    val description=AppText.get(R.string.ui_116, level)
    Canvas(Modifier.fillMaxWidth().height(330.dp).clipToBounds().semantics{contentDescription=description}.pointerInput(hours){detectTapGestures{p->index=(((p.x/size.width*1000-95)/880).coerceIn(0f,1f)*(hours.size-1)).roundToInt()}}){
        val c=drawContext.canvas.nativeCanvas;c.save();c.clipRect(0f,0f,size.width,size.height);c.scale(size.width/1000f,size.height/640f);drawWeatherCharts(c,hours,level,zone,red,index);c.restore()
    }
    if(hours.size>1)Slider(index.toFloat(),{index=it.roundToInt()},valueRange=0f..hours.lastIndex.toFloat(),steps=(hours.size-2).coerceAtLeast(0),modifier=Modifier.semantics{contentDescription=AppText.get(R.string.ui_117)})
    Text(displayTime(hour.instant,site,utc),style=MaterialTheme.typography.titleMedium)
    val lead=Duration.between(forecast.fetched,hour.instant).toDays()
    if(lead>5)Text(if(lead>10)AppText.get(R.string.ui_118) else AppText.get(R.string.ui_119),style=MaterialTheme.typography.bodySmall)
    val delta=hour.values["temperature_2m"]?.let{temp->hour.values["dew_point_2m"]?.let{temp-it}}
    Text(AppText.get(R.string.ui_126, delta?.let{number(it,1)} ?: "—", when{delta==null->AppText.get(R.string.ui_122);delta<2->AppText.get(R.string.ui_123);delta<3->AppText.get(R.string.ui_124);else->AppText.get(R.string.ui_125)}),style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={onTime(hour.instant)}){Text(AppText.get(R.string.ui_127))}
    WeatherHourCard(hour,level,site,utc)
    FileExport(AppText.get(R.string.ui_128),"MarsEvents-conditions-$date.png","image/png"){
        val bitmap=Bitmap.createBitmap(1500,1035,Bitmap.Config.ARGB_8888);val c=AndroidCanvas(bitmap);c.scale(1.5f,1.5f);drawWeatherCharts(c,hours,level,zone,red,index)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=if(red)AndroidColor.RED else AndroidColor.WHITE;textSize=16f}
        c.drawText("MarsEvents · $date · ${zone.id} · Open-Meteo · CC BY 4.0",15f,664f,p)
        try{java.io.ByteArrayOutputStream().use{out->check(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));out.toByteArray()}}finally{bitmap.recycle()}
    }
}
internal fun drawWeatherCharts(c:AndroidCanvas,hours:List<WeatherHour>,level:Int,zone:ZoneId,red:Boolean,selected:Int) {
    val background=Paint().apply{color=if(red)AndroidColor.BLACK else AndroidColor.rgb(5,7,12)}
    c.drawRect(0f,0f,1000f,640f,background)
    if(hours.isEmpty())return
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=17f};val ink=if(red)AndroidColor.RED else AndroidColor.rgb(220,225,237)
    data class Panel(val title:String,val fields:List<Pair<String,String>>,val floor:Double?,val ceiling:Double?)
    val panels=listOf(Panel(AppText.get(R.string.ui_131),listOf("cloud_cover_low" to AppText.get(R.string.ui_133),"cloud_cover_mid" to AppText.get(R.string.ui_135),"cloud_cover_high" to AppText.get(R.string.ui_137),"cloud_cover" to AppText.get(R.string.ui_139)),0.0,100.0),
        Panel(AppText.get(R.string.ui_140),listOf("temperature_2m" to AppText.get(R.string.ui_141),"dew_point_2m" to AppText.get(R.string.ui_142)),null,null),
        Panel(AppText.get(R.string.ui_143),listOf("wind_speed_10m" to AppText.get(R.string.ui_145),"wind_gusts_10m" to AppText.get(R.string.ui_147)),0.0,null),
        Panel(AppText.get(R.string.ui_148, level),listOf("wind_speed_${level}hPa" to AppText.get(R.string.ui_150)),0.0,null))
    val colors=listOf(AndroidColor.rgb(103,201,220),AndroidColor.rgb(255,185,116),AndroidColor.rgb(179,142,234),AndroidColor.rgb(224,231,236))
    fun x(i:Int)=95f+880f*i/max(1,hours.lastIndex)
    panels.forEachIndexed{row,panel->
        val top=row*151f+31;val bottom=top+105;val values=hours.flatMap{h->panel.fields.mapNotNull{h.values[it.first]}}
        val low=panel.floor ?: floor((values.minOrNull() ?: 0.0)-1);val high=max(low+1,panel.ceiling ?: ceil((values.maxOrNull() ?: 1.0)*1.1+1))
        fun y(v:Double)=bottom-((v-low)/(high-low)*105).toFloat()
        p.color=ink;p.style=Paint.Style.FILL;p.textSize=17f;c.drawText(panel.title,12f,top-11,p)
        for(tick in 0..2){val value=low+(high-low)*tick/2;p.alpha=55;p.strokeWidth=1f;c.drawLine(95f,y(value),975f,y(value),p);p.alpha=255;p.textSize=15f;c.drawText(number(value,0),25f,y(value)+5,p)}
        panel.fields.forEachIndexed{i,(field,label)->
            p.color=if(red)AndroidColor.rgb((255-i*35).coerceAtLeast(100),0,0)else colors[i];p.style=Paint.Style.STROKE;p.strokeWidth=2.5f
            val path=Path();var open=false;hours.forEachIndexed{j,h->val v=h.values[field];if(v==null)open=false else{if(open)path.lineTo(x(j),y(v))else path.moveTo(x(j),y(v));open=true}};c.drawPath(path,p)
            p.style=Paint.Style.FILL;p.textSize=16f;c.drawText(label,380f+i*145,top-11,p)
        }
        p.color=ink;p.alpha=130;c.drawLine(x(selected.coerceIn(hours.indices)),top,x(selected.coerceIn(hours.indices)),bottom,p);p.alpha=255
        if(values.isEmpty()){p.textSize=18f;c.drawText(AppText.get(R.string.ui_151),330f,top+55,p)}
    }
    val fmt=DateTimeFormatter.ofPattern("HH:mm").withZone(zone);p.color=ink;p.textSize=16f
    for(i in 0..4){val index=hours.lastIndex*i/4;c.drawText(fmt.format(hours[index].instant),x(index)-24,633f,p)}
}
