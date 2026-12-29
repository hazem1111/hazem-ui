package com.glassui.app.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import com.glassui.app.controls.QuickTile
import com.glassui.app.notifications.GlassNotification
import com.glassui.app.notifications.NotificationGroup
import com.glassui.app.theme.ClearStyle
import com.glassui.app.theme.NoteLayout
import com.glassui.app.theme.PressStyle
import com.glassui.app.theme.Presets
import com.glassui.app.theme.SliderStyle
import com.glassui.app.theme.TileLayout
import com.glassui.app.theme.hideTile
import com.glassui.app.theme.moveTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w411dp-h891dp-xhdpi")
class PanelTest {
    @get:Rule val compose = createComposeRule()

    private val events = mutableListOf<PanelEvent>()

    private fun note(key: String, clearable: Boolean = true, reply: Boolean = false) = GlassNotification(
        key, "app", "تطبيق", "عنوان $key", "نص $key", 1, clearable, false, "app", reply,
    )

    private fun show(page: PanelPage, vararg notes: GlassNotification) = compose.setContent {
        val groups = if (notes.isEmpty()) emptyList() else listOf(NotificationGroup("app", notes.toList()))
        Panel(PanelState(page, groups = groups), Presets.CLEAR, { events += it })
    }

    @Test
    fun eachPageShowsOnlyItsOwnContent() {
        show(PanelPage.NOTIFICATIONS, note("1"))
        compose.onNodeWithText("عنوان 1").assertIsDisplayed()
        compose.onAllNodesWithText("بلوتوث").assertCountEquals(0)
    }

    @Test
    fun groupExpandsAndCollapses() {
        show(PanelPage.CONTROLS)
        compose.onAllNodesWithText("حاسبة").assertCountEquals(0)
        compose.onNodeWithContentDescription("كل الأيقونات").performTouchInput {
            click(Offset(width / 2f, 4f))
        }
        compose.onNodeWithText("حاسبة").assertIsDisplayed()
        compose.onNodeWithText("الطاقة").assertIsDisplayed()
        compose.onNodeWithContentDescription("اختصر الأيقونات").performTouchInput {
            click(Offset(width / 2f, 4f))
        }
        compose.onAllNodesWithText("حاسبة").assertCountEquals(0)
        assertEquals(emptyList<PanelEvent>(), events)
    }

    @Test
    fun tilesReportTapAndLongPress() {
        show(PanelPage.CONTROLS)
        compose.onNodeWithContentDescription("كشاف").performClick()
        compose.onNodeWithText("واي فاي").performTouchInput { longClick() }
        assertEquals(listOf(PanelEvent.Press(QuickTile.TORCH), PanelEvent.LongPress(QuickTile.WIFI)), events)
    }

    @Test
    fun sliderFillsFromTheRightInArabic() {
        show(PanelPage.CONTROLS)
        compose.onNodeWithContentDescription("السطوع").performTouchInput {
            click(Offset(width * 0.25f, height / 2f))
        }
        val sent = events.filterIsInstance<PanelEvent.Brightness>().last().fraction
        assertEquals(0.75f, sent, 0.02f)
    }

    @Test
    fun swipeDismissesClearable() {
        show(PanelPage.NOTIFICATIONS, note("1"))
        compose.onNodeWithTag("notification").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(listOf<PanelEvent>(PanelEvent.Dismiss("1")), events)
    }

    @Test
    fun swipeKeepsWhatCannotBeCleared() {
        show(PanelPage.NOTIFICATIONS, note("1", clearable = false))
        compose.onNodeWithTag("notification").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(emptyList<PanelEvent>(), events)
        compose.onAllNodesWithText("امسح الكل").assertCountEquals(0)
    }

    @Test
    fun hiddenMessagesOfOneAppCanBeOpened() {
        show(PanelPage.NOTIFICATIONS, note("1"), note("2"), note("3"))
        compose.onAllNodesWithText("عنوان 2").assertCountEquals(0)
        compose.onNodeWithText("+2").performClick()
        compose.onNodeWithText("عنوان 3").assertIsDisplayed()
    }

    @Test
    fun replyAndOpenReportTheirNotification() {
        show(PanelPage.NOTIFICATIONS, note("1", reply = true))
        compose.onNodeWithText("رد").performClick()
        compose.onNodeWithText("نص 1").performClick()
        assertEquals(listOf(PanelEvent.Reply("1"), PanelEvent.Open("1")), events)
    }

    @Test
    fun emptyListSaysSo() {
        show(PanelPage.NOTIFICATIONS)
        compose.onNodeWithText("ماكو إشعارات").assertIsDisplayed()
    }

    @Test
    fun footerSwitchesPageAndReturnsToSamsung() {
        show(PanelPage.CONTROLS)
        compose.onNodeWithContentDescription("الإشعارات").performClick()
        compose.onNodeWithText("واجهة سامسونج").performClick()
        assertEquals(listOf(PanelEvent.ShowPage(PanelPage.NOTIFICATIONS), PanelEvent.UseSamsung), events)
    }

    @Test
    fun everyLayoutShowsTheChosenIconsInOrderAndTheyWork() {
        var theme by mutableStateOf(Presets.CLEAR)
        compose.setContent { Panel(PanelState(PanelPage.CONTROLS), theme, { events += it }) }
        for (layout in TileLayout.entries) for (press in PressStyle.entries) {
            theme = Presets.CLEAR.moveTile(4, 0).hideTile(QuickTile.AIRPLANE).copy(layout = layout, press = press)
            compose.waitForIdle()
            events.clear()
            compose.onAllNodesWithText("طيران").assertCountEquals(0)
            compose.onAllNodesWithContentDescription("طيران").assertCountEquals(0)
            // The first icon of the order is large, so its name is always visible.
            compose.onNodeWithText("كشاف").performClick()
            assertEquals("$layout $press", listOf<PanelEvent>(PanelEvent.Press(QuickTile.TORCH)), events)
        }
    }

    @Test
    @Config(qualifiers = "ar-w411dp-h891dp")
    fun brightnessAndVolumeStayInReachUnderManyIcons() {
        var theme by mutableStateOf(Presets.CLEAR)
        compose.setContent { Panel(PanelState(PanelPage.CONTROLS), theme, { events += it }) }
        for (layout in TileLayout.entries) {
            theme = Presets.CLEAR.copy(layout = layout)
            compose.onNodeWithContentDescription("الصوت").assertIsDisplayed()
        }
    }

    @Test
    fun everySliderStyleFollowsTheFinger() {
        var theme by mutableStateOf(Presets.CLEAR)
        compose.setContent { Panel(PanelState(PanelPage.CONTROLS), theme, { events += it }) }
        for (style in SliderStyle.entries) {
            theme = Presets.CLEAR.copy(slider = style)
            compose.waitForIdle()
            compose.onNodeWithContentDescription("السطوع").performTouchInput {
                click(if (style == SliderStyle.VERTICAL) Offset(center.x, height * 0.2f) else Offset(width * 0.2f, center.y))
            }
            assertEquals("$style", 0.8f, events.filterIsInstance<PanelEvent.Brightness>().last().fraction, 0.03f)
        }
    }

    @Test
    fun separateCardsShowEveryMessageAndEveryEffectDismisses() {
        var theme by mutableStateOf(Presets.CLEAR)
        val group = NotificationGroup("app", listOf(note("1"), note("2")))
        compose.setContent {
            key(theme) { Panel(PanelState(PanelPage.NOTIFICATIONS, groups = listOf(group)), theme, { events += it }) }
        }
        for (layout in listOf(NoteLayout.CARD, NoteLayout.LINE)) for (clear in ClearStyle.entries) {
            theme = Presets.CLEAR.copy(noteLayout = layout, clear = clear)
            compose.waitForIdle()
            events.clear()
            compose.onNodeWithText("عنوان 2").assertIsDisplayed()
            compose.onAllNodesWithTag("notification")[1].performTouchInput { swipeLeft() }
            compose.waitForIdle()
            assertEquals("$layout $clear", listOf<PanelEvent>(PanelEvent.Dismiss("2")), events)
        }
    }

    @Test
    fun swipeUpCloses() {
        show(PanelPage.CONTROLS)
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.6f) }
        assertTrue(PanelEvent.Close in events)
    }
}
