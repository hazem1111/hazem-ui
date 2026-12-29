package com.glassui.app.studio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.glassui.app.controls.QuickTile
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.IconStyle
import com.glassui.app.theme.Presets
import com.glassui.app.theme.TileShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w411dp-h891dp-xhdpi")
class StudioScreenTest {
    @get:Rule val compose = createComposeRule()

    private var theme by mutableStateOf(Presets.CLEAR)
    private var designs by mutableStateOf(emptyList<GlassTheme>())

    private fun show() = compose.setContent { StudioScreen(theme, designs, { theme = it }, { designs = it }) }

    private fun open(tab: String) = compose.onNodeWithText(tab).performScrollTo().performClick()

    @Test
    fun choosingALookWearsItAndUndoReturns() {
        show()
        compose.onNodeWithText("حلوى").performScrollTo().performClick()
        assertEquals(Presets.CANDY, theme)
        compose.onNodeWithText("تراجع").performClick()
        assertEquals(Presets.CLEAR, theme)
    }

    @Test
    fun iconStyleAndShapeChange() {
        show()
        open("الأيقونات")
        compose.onNodeWithText("مرسومة بالإيد").performScrollTo().performClick()
        compose.onNodeWithText("ورقة").performScrollTo().performClick()
        assertEquals(
            Presets.CLEAR.copy(id = "custom", iconStyle = IconStyle.HAND, tileShape = TileShape.LEAF), theme,
        )
    }

    @Test
    fun holdingAndDraggingAnIconMovesIt() {
        show()
        open("الأيقونات")
        compose.onNodeWithTag("order").performScrollTo().performTouchInput {
            // From the first place, top right in Arabic, to the third.
            down(Offset(width * 0.9f, 30f))
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(Offset(-width * 0.05f, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf(QuickTile.BLUETOOTH, QuickTile.ROTATION, QuickTile.WIFI), theme.tiles.take(3))
        assertEquals(24, theme.tiles.size)
    }

    @Test
    fun buttonsMoveHideAndBringBackAnIcon() {
        show()
        open("الأيقونات")
        compose.onNode(hasText("بلوتوث") and hasAnyAncestor(hasTestTag("order"))).performScrollTo().performClick()
        compose.onNodeWithContentDescription("قدّم بلوتوث").performScrollTo().performClick()
        assertEquals(QuickTile.BLUETOOTH, theme.tiles.first())
        compose.onNodeWithContentDescription("شيل بلوتوث").performScrollTo().performClick()
        assertFalse(QuickTile.BLUETOOTH in theme.tiles)
        compose.onNode(hasText("بلوتوث") and hasAnyAncestor(hasTestTag("options"))).performScrollTo().performClick()
        assertEquals(QuickTile.BLUETOOTH, theme.tiles.last())
    }

    @Test
    fun designsAreSavedAppliedAndDeleted() {
        show()
        theme = Presets.CITY
        compose.onNodeWithText("احفظ التصميم").performScrollTo().performClick()
        assertEquals(listOf(Presets.CITY), designs)
        theme = Presets.CLEAR
        compose.onNodeWithText("تصميم 1").performScrollTo().performClick()
        assertEquals(Presets.CITY, theme)
        compose.onNodeWithContentDescription("احذف تصميم 1").performScrollTo().performClick()
        assertEquals(emptyList<GlassTheme>(), designs)
    }

    @Test
    fun slidersEditTheGlass() {
        show()
        open("الزجاج")
        compose.onNodeWithTag("الضبابية").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(12f) }
        assertEquals(Presets.CLEAR.copy(id = "custom", blurDp = 12), theme)
    }

    @Test
    fun everyTabOpens() {
        show()
        for (tab in listOf("الأيقونات", "الزجاج", "الشريط", "الإشعارات", "الحركة", "الصلاحيات", "ستايلات")) {
            open(tab)
            compose.waitForIdle()
        }
    }
}
