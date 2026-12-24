package org.marsevents

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue

class LocaleDeviceTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun appLanguageSelectionSurvivesRecreation() {
        assumeTrue(Build.VERSION.SDK_INT>=33)
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        try {
            compose.waitUntil(15000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("More").performClick()
            compose.onNodeWithText("Follow Android").performScrollTo().performClick()
            compose.onNodeWithText("Ελληνικά").performClick()
            compose.waitUntil(15000){compose.onAllNodesWithText("Γλώσσα").fetchSemanticsNodes().isNotEmpty()}
            assertEquals("el",AppLanguage.selected(instrumentation.targetContext))
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000){compose.onAllNodesWithText("Γλώσσα").fetchSemanticsNodes().isNotEmpty()}
            assertEquals("el",compose.activity.resources.configuration.locales[0].language)
        }finally {
            instrumentation.runOnMainSync{AppLanguage.choose(instrumentation.targetContext,"")}
        }
    }

    @Test fun frenchSelectionSurvivesRecreation() {
        assumeTrue(Build.VERSION.SDK_INT>=33)
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val original=AppLanguage.selected(instrumentation.targetContext)
        try {
            instrumentation.runOnMainSync{AppLanguage.choose(instrumentation.targetContext,"en")}
            compose.waitUntil(15000){compose.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("More").performClick()
            compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("English"))
            compose.onNodeWithText("English").performClick()
            compose.onNodeWithText("Français").performClick()
            compose.waitUntil(15000){compose.onAllNodesWithText("Langue").fetchSemanticsNodes().isNotEmpty()}
            assertEquals("fr",AppLanguage.selected(instrumentation.targetContext))
            assertEquals("fr",compose.activity.resources.configuration.locales[0].language)
            assertEquals("Fichier enregistré.",compose.activity.getString(R.string.export_saved))
            compose.onAllNodesWithText("Plus").onLast().assertExists()
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000){compose.onAllNodesWithText("Langue").fetchSemanticsNodes().isNotEmpty()}
            assertEquals("fr",AppLanguage.selected(instrumentation.targetContext))
            assertEquals("fr",compose.activity.resources.configuration.locales[0].language)
            compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Science, saisons et atterrissages sur Mars"))
            compose.onNodeWithText("Science, saisons et atterrissages sur Mars").performClick()
            compose.onNodeWithText("Rechercher dans tous les chapitres").performTextReplacement("atmosphere")
            compose.onNodeWithTag("science-library").performScrollToNode(hasText("05 · Atmosphère et météo"))
            compose.onNodeWithText("05 · Atmosphère et météo").performClick()
            compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Sources scientifiques"))
            compose.onNodeWithText("Sources scientifiques").assertExists()
        } finally {
            instrumentation.runOnMainSync{AppLanguage.choose(instrumentation.targetContext,original)}
        }
    }
}
