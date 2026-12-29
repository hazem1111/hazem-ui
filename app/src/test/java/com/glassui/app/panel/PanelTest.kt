package com.glassui.app.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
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
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.glassui.app.controls.Connections
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.DeviceKind
import com.glassui.app.controls.NameAccess
import com.glassui.app.controls.PairedDevice
import com.glassui.app.controls.QuickTile
import com.glassui.app.controls.WifiSpot
import com.glassui.app.notifications.GlassNotification
import com.glassui.app.notifications.NotificationGroup
import com.glassui.app.status.StatusModel
import com.glassui.app.theme.ClearStyle
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.NoteLayout
import com.glassui.app.theme.PageStyle
import com.glassui.app.theme.PopupStyle
import com.glassui.app.theme.Presets
import com.glassui.app.theme.PressStyle
import com.glassui.app.theme.SliderStyle
import com.glassui.app.theme.TileLayout
import com.glassui.app.theme.hideTile
import com.glassui.app.theme.moveTile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        compose.onNodeWithContentDescription("طيران").performTouchInput { longClick() }
        assertEquals(listOf(PanelEvent.Press(QuickTile.TORCH), PanelEvent.LongPress(QuickTile.AIRPLANE)), events)
    }

    @Test
    fun wifiIconSwitchesAndItsNameOpensTheCard() {
        show(PanelPage.CONTROLS)
        compose.onNodeWithContentDescription("واي فاي").performClick()
        compose.onNodeWithText("واي فاي").performClick()
        compose.onNodeWithContentDescription("بلوتوث").performTouchInput { longClick() }
        assertEquals(
            listOf(
                PanelEvent.Press(QuickTile.WIFI), PanelEvent.Details(QuickTile.WIFI),
                PanelEvent.Details(QuickTile.BLUETOOTH),
            ),
            events,
        )
    }

    private var state by mutableStateOf(PanelState())

    private fun showCard(theme: GlassTheme = Presets.CLEAR) {
        state = PanelState(
            controls = ControlsState(setOf(QuickTile.WIFI, QuickTile.BLUETOOTH)),
            status = StatusModel(wifiLevel = 4),
        )
        compose.setContent {
            Panel(state, theme, {
                events += it
                if (it is PanelEvent.Details) state = state.copy(details = it.tile)
            })
        }
    }

    @Test
    fun cardGrowsFromItsButtonAndGoesBack() {
        showCard()
        val button = compose.onNodeWithText("واي فاي").getBoundsInRoot()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("واي فاي").performClick()
        compose.mainClock.advanceTimeUntil(500) { compose.onAllNodesWithTag("popup").fetchSemanticsNodes().isNotEmpty() }
        val start = compose.onNodeWithTag("popup").getBoundsInRoot()
        assertTrue("starts at the button: $start $button", start.top - button.top < 60.dp && start.left > 100.dp)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val card = compose.onNodeWithTag("popup").getBoundsInRoot()
        assertEquals(411f - 36f, card.width.value, 1f)
        assertTrue("$card", card.height > 400.dp)
        compose.onNodeWithText("تم").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithTag("popup").assertCountEquals(0)
        compose.onNodeWithText("واي فاي").assertIsDisplayed()
    }

    @Test
    fun cardShowsNamesAndItsButtonsWorkInEveryStyle() {
        var theme by mutableStateOf(Presets.CLEAR)
        state = PanelState(
            controls = ControlsState(setOf(QuickTile.WIFI, QuickTile.BLUETOOTH)), status = StatusModel(wifiLevel = 4),
            connections = Connections(
                NameAccess.ALLOWED, "Home", listOf(WifiSpot("Cafe", 2)), NameAccess.ALLOWED,
                listOf(PairedDevice("Buds", DeviceKind.AUDIO, true)),
            ),
            details = QuickTile.WIFI,
        )
        compose.setContent { Panel(state, theme, { events += it }) }
        for (style in PopupStyle.entries) {
            theme = Presets.CLEAR.copy(popup = style)
            events.clear()
            compose.onNodeWithText("Cafe").assertIsDisplayed()
            compose.onNodeWithText("التفاصيل").performClick()
            compose.onNodeWithContentDescription("واي فاي").performClick()
            assertEquals(listOf(PanelEvent.LongPress(QuickTile.WIFI), PanelEvent.Press(QuickTile.WIFI)), events)
        }
        state = state.copy(details = QuickTile.BLUETOOTH)
        compose.onNodeWithText("Buds").assertIsDisplayed()
        compose.onAllNodesWithText("Cafe").assertCountEquals(0)
    }

    @Test
    fun cardAsksForNamesAndATapOutsideClosesOnlyTheCard() {
        showCard()
        compose.onNodeWithText("واي فاي").performClick()
        compose.onNodeWithText("اسمح بإظهار الأسماء").performClick()
        assertEquals(PanelEvent.AllowNames, events.last())
        compose.onRoot().performTouchInput { click(Offset(center.x, height * 0.95f)) }
        assertEquals(PanelEvent.Details(null), events.last())
        assertFalse(PanelEvent.Close in events)
    }

    @Test
    fun everyPageStyleChangesPageAndKeepsBothTouchable() {
        var theme by mutableStateOf(Presets.CLEAR)
        state = PanelState(groups = listOf(NotificationGroup("app", listOf(note("1")))))
        compose.setContent {
            Panel(state, theme, {
                events += it
                if (it is PanelEvent.ShowPage) state = state.copy(page = it.page)
            })
        }
        for (style in PageStyle.entries) {
            theme = Presets.CLEAR.copy(pages = style)
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.3f, height * 0.7f), Offset(width * 0.8f, height * 0.7f)) }
            compose.waitForIdle()
            compose.onNodeWithText("عنوان 1").performClick()
            assertEquals("$style", PanelEvent.Open("1"), events.last())
            compose.onNodeWithContentDescription("الأيقونات").performClick()
            compose.onNodeWithContentDescription("كشاف").performClick()
            assertEquals("$style", PanelEvent.Press(QuickTile.TORCH), events.last())
        }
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
    fun footerOnlySwitchesPage() {
        show(PanelPage.CONTROLS)
        compose.onNodeWithContentDescription("الإشعارات").performClick()
        compose.onAllNodesWithText("واجهة سامسونج").assertCountEquals(0)
        assertEquals(listOf<PanelEvent>(PanelEvent.ShowPage(PanelPage.NOTIFICATIONS)), events)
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
