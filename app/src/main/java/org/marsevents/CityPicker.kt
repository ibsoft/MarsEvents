package org.marsevents

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.marsevents.core.*

internal object CityData {
    @Volatile private var cached:CityIndex?=null
    @Synchronized fun load(context:Context):CityIndex=cached ?: CityIndex(context.assets.open("cities.tsv").reader(Charsets.UTF_8)).also{cached=it}
}
@Composable internal fun CityPicker(onClose:()->Unit,onSelect:(City)->Unit) {
    val context=LocalContext.current
    var online by rememberSaveable {mutableStateOf(false)}
    var query by rememberSaveable {mutableStateOf("")}
    val index by produceState<CityIndex?>(null){value=withContext(Dispatchers.IO){CityData.load(context)}}
    val results by produceState<List<City>>(emptyList(),query,index){delay(150);value=withContext(Dispatchers.Default){index?.search(query) ?: emptyList()}}
    AlertDialog(onDismissRequest=onClose,title={Text(stringResource(R.string.city_search))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        ValidatedTextField(query,{query=it},maxLength=100,label={Text(stringResource(R.string.city_query))},singleLine=true)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(!online,{online=false},label={Text(AppText.get(R.string.ui_232))});FilterChip(online,{online=true},label={Text(AppText.get(R.string.ui_233))})}
        if(online)OnlineCitySearch(query,onSelect) else {
        Text(stringResource(R.string.city_source),style=MaterialTheme.typography.bodySmall)
        if(index==null)LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.heightIn(max=320.dp)) {items(results,key={it.id}) {city->
            TextButton(onClick={onSelect(city)},modifier=Modifier.fillMaxWidth()){Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text("${city.name} · ${city.country}")
                Text(city.zoneId,style=MaterialTheme.typography.bodySmall)
            }}
        }}
        if(index!=null&&query.length>=2&&results.isEmpty())Text(stringResource(R.string.city_no_results))
        }
    }},confirmButton={TextButton(onClick=onClose){Text(stringResource(R.string.close))}})
}
