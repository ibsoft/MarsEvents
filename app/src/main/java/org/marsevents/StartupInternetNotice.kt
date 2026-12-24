package org.marsevents

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import java.util.concurrent.atomic.AtomicBoolean

/** Reads Android's validated default network; no probe URL or location is transmitted. */
internal object StartupInternetNotice {
    private val shown=AtomicBoolean(false)
    fun show(context:Context) {
        if(!shown.compareAndSet(false,true))return
        val manager=context.getSystemService(ConnectivityManager::class.java)
        val capabilities=runCatching{manager.getNetworkCapabilities(manager.activeNetwork)}.getOrNull()
        val message=when {
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true -> return
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)==true -> R.string.startup_internet_sign_in
            else -> R.string.startup_internet_offline
        }
        Toast.makeText(context,message,Toast.LENGTH_LONG).show()
    }
}
