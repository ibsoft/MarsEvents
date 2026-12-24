package org.marsevents

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.marsevents.core.*
import org.json.JSONObject
import java.io.File
import java.time.*
import java.time.temporal.ChronoUnit

/** Opt-in real-provider test, only using the dedicated public Athens fixture. */
class WeatherFlowTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun siteAndDirectionalCloudsLoadThroughExplicitButtons() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveWeather")=="1")
        val site=Site("fixture","Fixture Athens",37.9838,23.7275,0.0,"Europe/Athens",0.0)
        val engine=AstronomyEngine();val now=Instant.now().truncatedTo(ChronoUnit.HOURS)
        fun mars(t:Instant)=(engine.position(org.marsevents.core.Target.MARS,t,site) as Calculation.Available).value
        val instant=(0..24).map{now.plusSeconds(it*3600L)}.maxBy{mars(it).altitude}
        val position=mars(instant)
        assumeTrue(position.altitude>3)
        compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Set time").performScrollTo().performClick()
        compose.onNodeWithText("UTC").performTextReplacement(instant.toString());compose.onNodeWithText("Apply").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Load weather · send rounded location"))
        compose.onNodeWithText("Load weather · send rounded location").performClick()
        compose.waitUntil(30000){compose.onAllNodesWithText("Retrieved ",substring=true).fetchSemanticsNodes().isNotEmpty()}
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Sample toward Mars · send locations"))
        compose.onNodeWithText("Sample toward Mars · send locations").performClick()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val points=DirectionalClouds.points(site,position.altitude,position.azimuth)
        compose.waitUntil(30000){points.all{p->runCatching {
            val file=File(context.filesDir,"weather/${WeatherContract.coordinate(p.latitude)}_${WeatherContract.coordinate(p.longitude)}_best_match.json")
            val cache=JSONObject(file.readText())
            val forecast=WeatherContract.decode(cache.getString("forecast"),Instant.parse(cache.getString("fetched")))
            forecast.hourAt(instant)?.values?.get(p.field)!=null
        }.getOrDefault(false)}}
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Forecast explorer"))
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Next day ›"))
        compose.onNodeWithText("Next day ›").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Download conditions chart · PNG"))
        compose.onNodeWithText("Download conditions chart · PNG").assertIsEnabled()
        compose.onNodeWithText("Weather response could not be validated.").assertDoesNotExist()
        compose.onNodeWithText("Weather service error; cached data is retained.").assertDoesNotExist()
    }
}
