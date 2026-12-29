package com.glassui.app.studio

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.Presets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-ldrtl-w411dp-h891dp-xhdpi")
class StudioScreenTest {
    @get:Rule val compose = createComposeRule()

    private var result: GlassTheme? = null

    private fun show() = compose.setContent {
        Column(Modifier.verticalScroll(rememberScrollState())) { StudioScreen(Presets.CLEAR) { result = it } }
    }

    @Test
    fun choosingPresetEmitsIt() {
        show()
        compose.onNodeWithText("نيون").performScrollTo().performClick()
        assertEquals(Presets.NEON, result)
    }

    @Test
    fun editingCreatesCustomTheme() {
        show()
        compose.onNodeWithTag("الضبابية").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(12f) }
        assertEquals(Presets.CLEAR.copy(id = "custom", blurDp = 12), result)
    }
}
