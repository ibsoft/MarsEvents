package org.marsevents

import android.content.Context
import android.util.AtomicFile
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.io.File
import java.time.*

private class WeatherCache(context:Context,site:Site,private val model:WeatherModel) {
    private val dir=File(context.filesDir,"weather").apply{mkdirs()}
    private val file=AtomicFile(File(dir,"${WeatherContract.coordinate(site.latitude)}_${WeatherContract.coordinate(site.longitude)}_${model.api}.json"))
    fun load():WeatherForecast?=runCatching {
        require(file.baseFile.length()<=WeatherContract.maxBytes*2L)
        val data=JSONObject(String(file.readFully(),Charsets.UTF_8))
        WeatherContract.decode(data.getString("forecast"),Instant.parse(data.getString("fetched")),model)
    }.getOrNull()
    fun save(success:WeatherResult.Success) {
        val data=JSONObject().put("fetched",success.forecast.fetched.toString()).put("forecast",success.json).toString().toByteArray()
        val stream=file.startWrite();try{stream.write(data);file.finishWrite(stream)}catch(e:Exception){file.failWrite(stream);throw e}
        dir.listFiles()?.filter{System.currentTimeMillis()-it.lastModified()>Duration.ofDays(14).toMillis()}?.forEach{it.delete()}
    }
}
@Composable internal fun WeatherView(site:Site,instant:Instant,utc:Boolean,red:Boolean=false,onTime:(Instant)->Unit={}) {
    var primary by rememberSaveable {mutableStateOf(WeatherModel.BEST.name)}
    var comparison by rememberSaveable {mutableStateOf(WeatherModel.ECMWF.name)}
    var compare by rememberSaveable {mutableStateOf(false)}
    SectionHeading(R.drawable.ic_sun,R.string.weather_title)
    Text(stringResource(R.string.weather_privacy),style=MaterialTheme.typography.bodySmall)
    Text(stringResource(R.string.weather_model_note),style=MaterialTheme.typography.bodySmall)
    ModelPicker(stringResource(R.string.weather_model),WeatherModel.valueOf(primary)){primary=it.name}
    key(site,primary){WeatherPanel(site,instant,utc,WeatherModel.valueOf(primary),red,onTime)}
    FilterChip(compare,{compare=!compare},label={Text(stringResource(R.string.weather_compare))})
    if(compare) {
        HorizontalDivider()
        ModelPicker(stringResource(R.string.weather_compare_model),WeatherModel.valueOf(comparison)){comparison=it.name}
        key(site,comparison){WeatherPanel(site,instant,utc,WeatherModel.valueOf(comparison),red,onTime)}
    }
}
@Composable private fun ModelPicker(label:String,selected:WeatherModel,onSelect:(WeatherModel)->Unit) {
    var expanded by remember {mutableStateOf(false)}
    Box {
        OutlinedButton(onClick={expanded=true}){Text("$label · ${selected.label}")}
        DropdownMenu(expanded,{expanded=false}) {
            WeatherModel.entries.forEach {m->DropdownMenuItem(text={Text(m.label)},onClick={onSelect(m);expanded=false})}
        }
    }
}
@Composable private fun WeatherPanel(site:Site,instant:Instant,utc:Boolean,model:WeatherModel,red:Boolean,onTime:(Instant)->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope();val links=LocalUriHandler.current
    val cache=remember(site){WeatherCache(context,site,model)}
    var forecast by remember(site){mutableStateOf<WeatherForecast?>(null)}
    var busy by remember(site){mutableStateOf(false)}
    var status by remember(site){mutableIntStateOf(0)}
    var cooldown by remember(site){mutableLongStateOf(0)}
    var level by rememberSaveable {mutableIntStateOf(250)}
    LaunchedEffect(cache){forecast=withContext(Dispatchers.IO){cache.load()}}
    LaunchedEffect(cooldown){if(cooldown>0){delay(cooldown*1000);cooldown=0}}
    MoreAction(stringResource(R.string.weather_fetch),R.drawable.ic_download,enabled=!busy&&cooldown==0L,onClick={scope.launch {
        busy=true;status=0
        val result=withContext(Dispatchers.IO){WeatherClient().fetch(site.latitude,site.longitude,model=model)}
        when(result) {
            is WeatherResult.Success->{forecast=result.forecast;withContext(Dispatchers.IO){runCatching{cache.save(result)}}}
            is WeatherResult.HttpError->{status=if(result.code==429)R.string.weather_rate_limited else R.string.weather_service_error;if(result.code==429)cooldown=(result.retryAfterSeconds ?: 60).coerceIn(1,86400)}
            WeatherResult.Timeout->status=R.string.weather_timeout
            WeatherResult.InvalidData->status=R.string.weather_invalid
            WeatherResult.Unavailable->status=R.string.weather_offline
        }
        busy=false
    }})
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(status!=0)Text(stringResource(status),color=MaterialTheme.colorScheme.error)
    val f=forecast
    if(f==null)Text(stringResource(R.string.weather_empty)) else {
        Text(stringResource(R.string.weather_retrieved,displayTime(f.fetched,site,utc)),style=MaterialTheme.typography.bodySmall)
        if(f.stale(Instant.now()))Text(stringResource(R.string.weather_stale),color=MaterialTheme.colorScheme.error)
        val current=f.hourAt(instant)
        if(current==null)Text(stringResource(R.string.weather_outside)) else {
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                WeatherContract.levels.forEach {p->FilterChip(level==p,{level=p},label={Text("$p hPa")})}
            }
            WeatherHourCard(current,level,site,utc)
            DirectionalWeather(site,instant,model,utc)

        }
        WeatherCharts(f,site,instant,utc,red,level,onTime)
        FileExport(stringResource(R.string.save_csv),"MarsEvents-weather-${model.api}-${f.fetched.toString().replace(':','-')}.csv","text/csv"){
            buildString {append("utc,");append(WeatherContract.units.entries.joinToString(","){"${it.key} [${it.value}]"});append("\r\n")
                f.hours.forEach {h->append(h.instant);append(',');append(WeatherContract.units.keys.joinToString(","){h.values[it]?.toString() ?: ""});append("\r\n")}
            }.toByteArray()
        }
    }
    Text(stringResource(R.string.weather_source),style=MaterialTheme.typography.bodySmall)
    TextButton(onClick={links.openUri("https://open-meteo.com/en/docs")}){Text("Open-Meteo ↗")}
}
@Composable internal fun WeatherHourCard(hour:WeatherHour,level:Int,site:Site,utc:Boolean) {
    fun value(key:String,digits:Int=0)=hour.values[key]?.let{number(it,digits)} ?: "—"
    Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(displayTime(hour.instant,site,utc),style=MaterialTheme.typography.titleSmall)
        listOf("cloud_cover" to R.string.cloud_total,"cloud_cover_low" to R.string.cloud_low,"cloud_cover_mid" to R.string.cloud_mid,"cloud_cover_high" to R.string.cloud_high).forEach{(key,label)->
            Text(stringResource(label)+" · "+value(key)+" %")
            hour.values[key]?.let{LinearProgressIndicator(progress={it.toFloat()/100},modifier=Modifier.fillMaxWidth())}
        }
        Text(stringResource(R.string.weather_surface,value("temperature_2m",1),value("relative_humidity_2m"),value("precipitation_probability"),value("precipitation",1)))
        Text(stringResource(R.string.weather_extra,value("dew_point_2m",1),value("wind_gusts_10m",1)))
        Text(stringResource(R.string.weather_wind,value("wind_speed_10m",1),value("wind_direction_10m")))
        Text(stringResource(R.string.weather_upper,level,value("wind_speed_${level}hPa",1),value("wind_direction_${level}hPa"),value("geopotential_height_${level}hPa")))
    }}
}

@Composable private fun DirectionalWeather(site:Site,instant:Instant,model:WeatherModel,utc:Boolean) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val position=remember(site,instant){(AstronomyEngine().position(org.marsevents.core.Target.MARS,instant,site) as? Calculation.Available)?.value}
    val points=remember(position){position?.let{DirectionalClouds.points(site,it.altitude,it.azimuth)} ?: emptyList()}
    val key=points.joinToString("|"){it.key}+model.api+instant.epochSecond/3600
    var forecasts by remember(key){mutableStateOf<Map<String,WeatherForecast>>(emptyMap())}
    var busy by remember{mutableStateOf(false)}
    var error by remember(key){mutableIntStateOf(0)}
    var cooldown by remember{mutableLongStateOf(0)}
    val caches=remember(site,model,points){points.associate{it.key to WeatherCache(context,site.copy(latitude=it.latitude,longitude=it.longitude),model)}}
    LaunchedEffect(key){forecasts=withContext(Dispatchers.IO){caches.mapNotNull{(k,v)->v.load()?.let{k to it}}.toMap()}}
    LaunchedEffect(cooldown){if(cooldown>0){delay(cooldown*1000);cooldown=0}}
    Text(stringResource(R.string.directional_title),style=MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.directional_note),style=MaterialTheme.typography.bodySmall)
    if(points.isEmpty())Text(stringResource(R.string.directional_unavailable)) else {
        // keyed subtree cancellation prevents displaying a response for an old direction/time.
        val currentKey by rememberUpdatedState(key)
        MoreAction(stringResource(R.string.directional_fetch),R.drawable.ic_download,enabled=!busy&&cooldown==0L,onClick={scope.launch {
            val requested=key;busy=true;error=0
            try {
                for(point in points.distinctBy{it.key}) {
                    ensureActive();if(currentKey!=requested)break
                    val result=withContext(Dispatchers.IO){WeatherClient().fetch(point.latitude,point.longitude,model=model)}
                    if(currentKey!=requested)break
                    when(result) {
                        is WeatherResult.Success->{forecasts=forecasts+(point.key to result.forecast);withContext(Dispatchers.IO){runCatching{caches[point.key]?.save(result)}}}
                        is WeatherResult.HttpError->{error=if(result.code==429)R.string.weather_rate_limited else R.string.weather_service_error;if(result.code==429){cooldown=(result.retryAfterSeconds ?: 60).coerceIn(1,86400);break}}
                        WeatherResult.Timeout->error=R.string.weather_timeout
                        WeatherResult.Unavailable->error=R.string.weather_offline
                        WeatherResult.InvalidData->error=R.string.weather_invalid
                    }
                }
            }finally{busy=false}
        }})
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(error!=0)Text(stringResource(error),color=MaterialTheme.colorScheme.error)
        points.forEach {p->
            val f=forecasts[p.key];val cloud=f?.hourAt(instant)?.values?.get(p.field)
            val label=stringResource(when(p.field){"cloud_cover_low"->R.string.cloud_low;"cloud_cover_mid"->R.string.cloud_mid;else->R.string.cloud_high})
            Text("$label · ${cloud?.let{number(it,0)} ?: "—"} % · ${number(p.distanceKm,1)} km",style=MaterialTheme.typography.bodyMedium)
            Text("${p.key} · ${number(p.layerKm,1)} km",style=MaterialTheme.typography.bodySmall)
            if(f!=null){Text(displayTime(f.fetched,site,utc),style=MaterialTheme.typography.bodySmall);if(f.stale(Instant.now()))Text(stringResource(R.string.weather_stale),color=MaterialTheme.colorScheme.error)}
        }
        FileExport(stringResource(R.string.save_csv),"MarsEvents-directional-${instant.toString().replace(':','-')}.csv","text/csv",forecasts.isNotEmpty()){
            ("utc,model,layer_km_above_observer,sample_latitude,sample_longitude,distance_km,cloud_percent,fetched_utc\r\n"+points.joinToString("\r\n",postfix="\r\n"){p->
                val f=forecasts[p.key];"$instant,${model.api},${p.layerKm},${WeatherContract.coordinate(p.latitude)},${WeatherContract.coordinate(p.longitude)},${p.distanceKm},${f?.hourAt(instant)?.values?.get(p.field) ?: ""},${f?.fetched ?: ""}"
            }).toByteArray()
        }
    }
}
