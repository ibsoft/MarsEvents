package org.marsevents

import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

/** Dedicated emulator only; run after AppTest creates its public fixture site. */
class ExportFlowTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun animationSavesThroughAndroidDocumentPicker() {
        compose.waitUntil(15000){compose.onAllNodesWithText("Fixture Athens").fetchSemanticsNodes().isNotEmpty()}
        compose.onNode(hasText("Mars") and SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Tab)).performClick()
        compose.onNodeWithText("Media & sharing").performScrollTo().performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Save animated GIF"))
        compose.onNodeWithText("Save animated GIF").performClick()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val automation=instrumentation.uiAutomation
        automation.serviceInfo=automation.serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS}
        fun all(node:AccessibilityNodeInfo?):List<AccessibilityNodeInfo> {
            if(node==null)return emptyList()
            return listOf(node)+(0 until node.childCount).flatMap{all(node.getChild(it))}
        }
        val deadline=System.currentTimeMillis()+30000
        var picker:AccessibilityNodeInfo?=null
        while(System.currentTimeMillis()<deadline) {
            val root=automation.rootInActiveWindow
            if(root?.packageName?.toString()?.contains("documentsui")==true){picker=root;break}
            Thread.sleep(100)
        }
        assertNotNull("Android document picker must open after encoding",picker)
        val name="MarsEvents-emulator-export-${System.currentTimeMillis()}.gif"
        val field=all(picker).firstOrNull{it.isEditable}
        assertNotNull("Document name field",field)
        assertTrue(field!!.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply{putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,name)}))
        val save=all(automation.rootInActiveWindow).firstOrNull{it.text?.toString()?.equals("save",ignoreCase=true)==true&&it.isClickable}
        assertNotNull("Document save action",save);assertTrue(save!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        compose.waitUntil(15000){compose.onAllNodesWithText("File saved.").fetchSemanticsNodes().isNotEmpty()}
        instrumentation.sendStatus(2,Bundle().apply{putString("exportFixture",name)})
    }
}
