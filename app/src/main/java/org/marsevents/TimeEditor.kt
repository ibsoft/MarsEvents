package org.marsevents

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import org.marsevents.core.*
import java.time.*

@Composable internal fun TimeEditor(instant:Instant,site:Site,onClose:()->Unit,onTime:(Instant)->Unit) {
    var local by rememberSaveable{mutableStateOf(false)}
    var value by rememberSaveable{mutableStateOf(instant.toString())}
    var offset by rememberSaveable{mutableStateOf("")}
    var invalid by rememberSaveable{mutableStateOf(false)}
    val timeIssue=if(local)FormInput.localTime(value,site.zone,offset,AstronomyEngine.first,AstronomyEngine.last)else FormInput.instant(value,AstronomyEngine.first,AstronomyEngine.last)
    val date=if(local)runCatching{LocalDateTime.parse(value.trim())}.getOrNull() else null
    val offsets=date?.let{site.zone.rules.getValidOffsets(it)} ?: emptyList()
    AlertDialog(onDismissRequest=onClose,title={Text(stringResource(R.string.set_time))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        FilterChip(local,onClick={
            val current=runCatching{if(local)resolveLocal(LocalDateTime.parse(value.trim()),site.zone,offset.takeIf{it.isNotBlank()}?.let(ZoneOffset::of)) else Instant.parse(value.trim())}.getOrDefault(instant)
            local=!local;value=if(local)current.atZone(site.zone).toLocalDateTime().toString() else current.toString();offset="";invalid=false
        },label={Text(stringResource(R.string.site_local_time))})
        Text(if(local)site.zoneId+" · YYYY-MM-DDTHH:mm:ss" else stringResource(R.string.utc_format))
        ValidatedTextField(value,{value=it;offset="";invalid=false},showErrors=invalid,validation={timeIssue},label={Text(if(local)stringResource(R.string.site_local_time) else "UTC")})
        if(local&&offsets.size>1) {
            Text(stringResource(R.string.dst_overlap))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {offsets.forEach {o->FilterChip(offset==o.id,{offset=o.id;invalid=false},label={Text("UTC${o.id}")})}}
        }
        
    }},confirmButton={TextButton(onClick={
        try {
            val selected=if(local)resolveLocal(LocalDateTime.parse(value.trim()),site.zone,offset.takeIf{it.isNotBlank()}?.let(ZoneOffset::of)) else Instant.parse(value.trim())
            require(AstronomyEngine().supported(selected));onTime(selected)
        }catch(_:Exception){invalid=true}
    }){Text(stringResource(R.string.apply))}},dismissButton={TextButton(onClick=onClose){Text(stringResource(R.string.cancel))}})
}
