package org.marsevents

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.locationbutton.compose.LocationButton
import androidx.core.locationbutton.compose.LocationButtonTextType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@SuppressLint("MissingPermission") // Both permissions are checked immediately before requesting updates.
internal suspend fun locateOnce(context:Context):Location=withTimeout(20000) {
    val fine=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
    val coarse=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
    if(!fine&&!coarse)throw SecurityException(AppText.get(R.string.ui_700))
    val manager=context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    suspendCancellableCoroutine {continuation->
        val listener=object:LocationListener {
            override fun onLocationChanged(location:Location) {
                val age=(SystemClock.elapsedRealtimeNanos()-location.elapsedRealtimeNanos)/1e9
                if(age !in 0.0..60.0||!location.hasAccuracy()||!location.latitude.isFinite()||!location.longitude.isFinite())return
                runCatching{manager.removeUpdates(this)}
                if(continuation.isActive)continuation.resume(location)
            }
            override fun onProviderEnabled(provider:String){}
            override fun onProviderDisabled(provider:String){}
            @Deprecated("Legacy callback") override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
        }
        continuation.invokeOnCancellation{runCatching{manager.removeUpdates(listener)}}
        var registered=0
        for(provider in manager.getProviders(true).filter{it!=LocationManager.PASSIVE_PROVIDER}) {
            if(!continuation.isActive)break
            try{manager.requestLocationUpdates(provider,0L,0f,listener,Looper.getMainLooper());registered++}catch(_:Exception){}
        }
        if(registered==0&&continuation.isActive)continuation.resumeWithException(IllegalStateException(AppText.get(R.string.ui_702)))
    }
}
@Composable internal fun DeviceLocation(onLocation:(Double,Double)->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope();val lifecycle=LocalLifecycleOwner.current.lifecycle
    var job by remember{mutableStateOf<Job?>(null)}
    var failed by remember{mutableStateOf(false)}
    var accuracy by remember{mutableStateOf<Float?>(null)}
    DisposableEffect(lifecycle){val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)job?.cancel()};lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer);job?.cancel()}}
    Text(stringResource(R.string.device_location_note),style=MaterialTheme.typography.bodySmall)
    if(job==null)LocationButton(textType=LocationButtonTextType.UsePreciseLocation,
        backgroundColor=MaterialTheme.colorScheme.primaryContainer,textColor=MaterialTheme.colorScheme.onPrimaryContainer,iconTint=MaterialTheme.colorScheme.onPrimaryContainer,
        onError={failed=true},onPermissionResult={granted->
            val coarse=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
            if(granted||coarse)job=scope.launch {
                failed=false
                try{val location=locateOnce(context);accuracy=location.accuracy;onLocation(location.latitude,location.longitude)}
                catch(_:TimeoutCancellationException){failed=true}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}finally{job=null}
            }else failed=true
        })
    else {LinearProgressIndicator();TextButton(onClick={job?.cancel()}){Text(stringResource(R.string.cancel))}}
    if(failed)Text(stringResource(R.string.location_unavailable),color=MaterialTheme.colorScheme.error)
    accuracy?.let{Text(stringResource(R.string.location_accuracy,number(it.toDouble(),0)),style=MaterialTheme.typography.bodySmall)}
}
