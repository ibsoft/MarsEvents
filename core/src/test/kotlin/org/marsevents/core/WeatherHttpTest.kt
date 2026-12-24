package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import java.time.*

class WeatherHttpTest {
    @Test fun realHttpClientAgainstPostmanSimulation() {
        val base=System.getenv("MARSEVENTS_WEATHER_SIM")
        assumeTrue("Start the saved Postman weather simulation",base!=null)
        fun fetch(path:String="",timeout:Int=2000)=WeatherClient("$base$path/v1/forecast",timeout).fetch(51.48,0.0)
        val success=fetch() as WeatherResult.Success
        assertEquals(168,success.forecast.hours.size)
        assertNotNull(success.forecast.hours.first().values["wind_speed_250hPa"])
        val missing=fetch("/null") as WeatherResult.Success
        assertNull(missing.forecast.hours.first().values["cloud_cover_low"])
        assertEquals(WeatherResult.InvalidData,fetch("/badunit"))
        assertEquals(WeatherResult.InvalidData,fetch("/oversize"))
        assertEquals(WeatherResult.HttpError(429,120),fetch("/rate"))
        assertEquals(WeatherResult.HttpError(503,null),fetch("/error"))
        val start=System.nanoTime();assertEquals(WeatherResult.Timeout,fetch("/slow",250))
        assertTrue("Timeout bounded",(System.nanoTime()-start)/1e9<2.0)
    }
}
