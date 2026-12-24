package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import com.google.gson.JsonParser
import java.time.*

class WeatherTest {
    private val raw get()=checkNotNull(javaClass.getResourceAsStream("/open-meteo-greenwich.json")).bufferedReader().use{it.readText()}
    private val fetched=Instant.parse("2026-12-23T14:46:00Z")
    @Test fun recordedLiveResponseCoverageCacheAndNulls() {
        val f=WeatherContract.decode(raw,fetched)
        assertEquals(168,f.hours.size)
        assertNull(f.hourAt(f.hours.first().instant.minusSeconds(1)))
        assertNull(f.hourAt(f.hours.last().instant.plusSeconds(3600)))
        assertEquals(f.hours.first(),f.hourAt(f.hours.first().instant.plusSeconds(3599)))
        assertFalse(f.stale(fetched.plusSeconds(3600)))
        assertTrue(f.stale(fetched.plusSeconds(10801)))
        val j=JsonParser.parseString(raw).asJsonObject;j.getAsJsonObject("hourly").getAsJsonArray("cloud_cover_low").set(0,com.google.gson.JsonNull.INSTANCE)
        assertNull(WeatherContract.decode(j.toString(),fetched).hours.first().values["cloud_cover_low"])
    }
    @Test fun malformedUnitsMisalignedTimeAndInvalidPhysicalValuesAreRejected() {
        for(change in listOf<(com.google.gson.JsonObject)->Unit>(
            {it.getAsJsonObject("hourly_units").addProperty("wind_speed_10m","km/h")},
            {it.getAsJsonObject("hourly").getAsJsonArray("time").remove(0)},
            {it.getAsJsonObject("hourly").getAsJsonArray("cloud_cover_mid").set(0,com.google.gson.JsonPrimitive(101))})) {
            val j=JsonParser.parseString(raw).asJsonObject;change(j)
            assertThrows(IllegalArgumentException::class.java){WeatherContract.decode(j.toString(),fetched)}
        }
        assertTrue(WeatherContract.query(37.9838,23.7275).contains("latitude=37.98&longitude=23.73"))
    }
    @Test fun expandedLiveFixturesAndModelSuffixes() {
        for((file,model) in listOf("open-meteo-expanded.json" to WeatherModel.BEST,"open-meteo-ecmwf.json" to WeatherModel.ECMWF)) {
            val text=checkNotNull(javaClass.getResourceAsStream("/$file")).bufferedReader().use{it.readText()}
            val f=WeatherContract.decode(text,fetched,model)
            assertEquals(384,f.hours.size)
            if(model==WeatherModel.ECMWF)for(i in 10..12)assertNull(f.hours[i].values["precipitation"])
            for(key in listOf("cloud_cover","dew_point_2m","wind_gusts_10m"))assertNotNull(f.hours.first().values[key])
            // Some provider responses suffix every variable with the selected model.
            val j=JsonParser.parseString(text).asJsonObject
            for(group in listOf("hourly","hourly_units")) {
                val obj=j.getAsJsonObject(group)
                WeatherContract.units.keys.forEach {key->val value=obj.remove(key);if(value!=null)obj.add("${key}_${model.api}",value)}
            }
            assertEquals(f,WeatherContract.decode(j.toString(),fetched,model))
        }
        assertTrue(WeatherContract.query(0.0,0.0,WeatherModel.ECMWF).contains("models=ecmwf_ifs025"))
    }
}
