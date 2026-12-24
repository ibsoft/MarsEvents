package org.marsevents

import android.content.Intent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import java.net.URLEncoder
import androidx.compose.ui.res.stringResource
import org.marsevents.core.*
import java.time.Instant

@Composable internal fun ShareObservation(instant:Instant,site:Site) {
    val context=LocalContext.current
    val links=LocalUriHandler.current
    var stellarium by remember{mutableStateOf(false)}
    var include by remember{mutableStateOf(false)}
    fun share(withSite:Boolean) {
        val text=ObservationLinks.create(instant,if(withSite)site else null)
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),null))
    }
    TextButton(onClick={share(false)}){Text(stringResource(R.string.share_time))}
    TextButton(onClick={include=true}){Text(stringResource(R.string.share_location_time))}
    TextButton(onClick={stellarium=true}){Text(stringResource(R.string.open_stellarium))}
    TextButton(onClick={links.openUri("https://planetary-events.github.io/?planet=mars&t="+URLEncoder.encode(instant.toString(),"UTF-8"))}){Text(stringResource(R.string.open_reference))}
    if(stellarium)AlertDialog(onDismissRequest={stellarium=false},title={Text(stringResource(R.string.open_stellarium))},text={Text(stringResource(R.string.stellarium_privacy))},
        confirmButton={TextButton(onClick={stellarium=false;links.openUri("https://stellarium-web.org/skysource/Mars?date="+URLEncoder.encode(instant.toString(),"UTF-8")+"&lat=${site.latitude}&lng=${site.longitude}&fov=0.01")}){Text(stringResource(R.string.open_external))}},dismissButton={TextButton(onClick={stellarium=false}){Text(stringResource(R.string.cancel))}})
    if(include)AlertDialog(onDismissRequest={include=false},title={Text(stringResource(R.string.share_location_time))},
        text={Text(stringResource(R.string.share_location_warning))},confirmButton={TextButton(onClick={include=false;share(true)}){Text(stringResource(R.string.share_action))}},dismissButton={TextButton(onClick={include=false}){Text(stringResource(R.string.cancel))}})
}
