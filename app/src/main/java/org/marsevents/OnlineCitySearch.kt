package org.marsevents
import android.util.AtomicFile
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import org.marsevents.core.*
import java.io.File
import java.time.Instant

@Composable internal fun OnlineCitySearch(query:String,onSelect:(City)->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope();val lang=androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language.takeIf{it.matches(Regex("[a-z]{2}"))} ?: "en"
 var results by remember(query,lang){mutableStateOf<List<City>>(emptyList())};var status by remember(query,lang){mutableStateOf("")};var busy by remember{mutableStateOf(false)};var cooldown by remember{mutableLongStateOf(0)}
 val currentQuery by rememberUpdatedState(query);val currentLang by rememberUpdatedState(lang)
 val cache=remember{AtomicFile(File(context.filesDir,"place-search-v1.json"))}
 LaunchedEffect(cooldown){if(cooldown>0){delay(cooldown*1000);cooldown=0}}
 Text("Online search sends only your typed place name to Open-Meteo. Nothing is sent while typing. Results use GeoNames; verify the exact observing coordinates and elevation.",style=MaterialTheme.typography.bodySmall)
 Button(enabled=query.trim().length>=2&&!busy&&cooldown==0L,onClick={scope.launch{
  val asked=query;val language=lang;busy=true;status="";cooldown=2
  try {
   val key="$language|${asked.trim().lowercase(java.util.Locale.ROOT)}"
   val cached=withContext(Dispatchers.IO){runCatching{if(cache.baseFile.length()>524288)error("Large cache");val j=JSONObject(String(cache.readFully()));j.optJSONObject(key)?.takeIf{Instant.parse(it.getString("received")).plusSeconds(30*86400L)>Instant.now()}?.getString("body")}.getOrNull()}
   val response=if(cached!=null)PublicFeedResult.Success(cached,Instant.now())else withContext(Dispatchers.IO){PublicFeedClient().fetch(GeocodingContract.url(asked,language))}
   if(currentQuery!=asked||currentLang!=language)return@launch
   when(response){is PublicFeedResult.Success->{
    val places=GeocodingContract.decode(response.text);results=places;status=if(places.isEmpty())"No matching places"else if(cached!=null)"Cached search result"else"${places.size} matching places"
    if(cached==null)withContext(Dispatchers.IO){runCatching{
     val j=runCatching{JSONObject(String(cache.readFully()))}.getOrDefault(JSONObject());if(j.length()>=20)j.keys().asSequence().firstOrNull()?.let{j.remove(it)}
     j.put(key,JSONObject().put("received",response.received.toString()).put("body",response.text));val bytes=j.toString().toByteArray();require(bytes.size<=524288)
     val out=cache.startWrite();try{out.write(bytes);cache.finishWrite(out)}catch(e:Exception){cache.failWrite(out);throw e}
    }}
   };is PublicFeedResult.HttpError->{status=if(response.status==429)"Search rate limit reached. Try later."else"Place search service error (${response.status}).";if(response.status==429)cooldown=response.retryAfterSeconds ?: 60}
    PublicFeedResult.Timeout->status="Place search timed out.";PublicFeedResult.InvalidData->status="Place search data could not be validated.";PublicFeedResult.Unavailable->status="Online search unavailable. Offline search still works."
   }
  }catch(e:CancellationException){throw e}catch(_:Exception){status="Place search data could not be validated."}finally{busy=false}
 }}){Text("Search online · send place name")}
 if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
 if(status.isNotEmpty())Text(status,style=MaterialTheme.typography.bodySmall)
 LazyColumn(Modifier.heightIn(max=260.dp)){items(results,key={it.id}){city->TextButton(onClick={onSelect(city)},modifier=Modifier.fillMaxWidth()){Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)){
  Text("${city.name} · ${city.country}");Text("${city.zoneId} · ${number(city.latitude,4)}, ${number(city.longitude,4)} · ${number(city.elevation,0)} m",style=MaterialTheme.typography.bodySmall)
 }}}}
 Text("Open-Meteo · GeoNames · CC BY 4.0",style=MaterialTheme.typography.labelSmall)
 TextButton(onClick={scope.launch{withContext(Dispatchers.IO){cache.delete()};status="Private search cache cleared"}}){Text("Clear online search cache")}
}
