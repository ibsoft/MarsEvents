package org.marsevents

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.marsevents.core.*
import java.time.Instant

@Composable internal fun DispersionView(altitude:Double?,instant:Instant) {
    var reference by rememberSaveable {mutableFloatStateOf(557.7f)}
    val links=LocalUriHandler.current
    SectionHeading(R.drawable.ic_sun,R.string.dispersion_title)
    Text(stringResource(R.string.dispersion_note),style=MaterialTheme.typography.bodySmall)
    Text(stringResource(R.string.dispersion_reference,number(reference.toDouble(),1)))
    Slider(reference,{reference=it},valueRange=350f..1000f)
    TextButton(onClick={reference=557.7f}){Text("557.7 nm")}
    if(altitude==null||altitude<2)Text(stringResource(R.string.dispersion_unavailable)) else {
        if(altitude<15)Text(stringResource(R.string.dispersion_low),color=MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.dispersion_altitude,number(altitude,2)))
        val wavelengths=listOf(412.0,434.0,450.0,557.7,630.0,650.0)
        Card(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            wavelengths.forEach {wave->
                val d=Dispersion.offset(wave,reference.toDouble(),altitude)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("${number(wave,1)} nm");Text(d?.let {"${if(it>0)"+" else ""}${number(it,3)}″"} ?: "—")}
            }
        }}
        Text(stringResource(R.string.dispersion_span,number(Dispersion.offset(450.0,650.0,altitude) ?: 0.0,3)))
        FileExport(stringResource(R.string.save_csv),"MarsEvents-dispersion-${instant.toString().replace(':','-')}.csv","text/csv") {
            buildString {append("utc,altitude_deg,wavelength_nm,reference_nm,offset_toward_zenith_arcsec,model\r\n")
                wavelengths.forEach{wave->append("$instant,$altitude,$wave,$reference,${Dispersion.offset(wave,reference.toDouble(),altitude)},Edlen1966_standard_dry_air_15C_101325Pa\r\n")}
            }.toByteArray()
        }
    }
    TextButton(onClick={links.openUri("https://doi.org/10.1088/0026-1394/2/2/002")}){Text("Edlén (1966) ↗")}
}
