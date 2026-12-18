package com.sweepcore.cleaner

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.sweepcore.cleaner.core.model.DebloatRisk
import com.sweepcore.cleaner.core.model.ShizukuState
import com.sweepcore.cleaner.ui.components.RiskBadge
import com.sweepcore.cleaner.ui.components.ShizukuStatusPill
import com.sweepcore.cleaner.ui.screens.IntroScreen
import com.sweepcore.cleaner.ui.theme.SweepCoreTheme
import org.junit.Rule
import org.junit.Test

class SweepComponentsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun statusPill_andRiskBadge_renderLabels() {
        composeRule.setContent {
            SweepCoreTheme {
                ShizukuStatusPill(state = ShizukuState.READY, onClick = {})
                RiskBadge(risk = DebloatRisk.RECOMMENDED)
            }
        }
        composeRule.onNodeWithText("Shizuku Ready").assertExists()
        composeRule.onNodeWithText("Recommended").assertExists()
    }

    @Test
    fun introScreen_rendersFirstPageAndActions() {
        composeRule.setContent {
            SweepCoreTheme {
                IntroScreen(onFinish = {})
            }
        }
        composeRule.onNodeWithText("Precision Storage Cleaner").assertExists()
        composeRule.onNodeWithText("Continue").assertExists()
        composeRule.onNodeWithText("Skip").assertExists()
    }
}
