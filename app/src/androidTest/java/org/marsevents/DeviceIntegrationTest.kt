package org.marsevents

import android.Manifest
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Rule
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.marsevents.core.*

class DeviceIntegrationTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun locationUsesOnlyExplicitlyGrantedDedicatedEmulatorFix() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("locationFixture")=="1")
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(compose.activity.packageName,Manifest.permission.ACCESS_COARSE_LOCATION)
        instrumentation.uiAutomation.grantRuntimePermission(compose.activity.packageName,Manifest.permission.ACCESS_FINE_LOCATION)
        run {
            val fix=runBlocking{withContext(Dispatchers.Main){locateOnce(compose.activity)}}
            assertEquals(51.48,fix.latitude,0.01);assertEquals(0.0,fix.longitude,0.01);assertTrue(fix.hasAccuracy())
        }
        // Revoke from adb after instrumentation finishes; in-process revocation can kill the runner.
    }
    @Test fun optionalPublicGreenwichForecastRunsOnAndroidNetworkStack() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveWeather")=="1")
        val result=WeatherClient().fetch(51.48,0.0)
        assertTrue("Actual provider response on Android: ${result::class.simpleName}",result is WeatherResult.Success)
        val forecast=(result as WeatherResult.Success).forecast
        assertTrue(forecast.hours.size>=24)
        assertNotNull(forecast.hours.first().values["wind_speed_250hPa"])
    }
}
