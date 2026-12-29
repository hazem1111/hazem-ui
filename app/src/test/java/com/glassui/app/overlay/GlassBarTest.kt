package com.glassui.app.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.glassui.app.panel.PanelPage
import com.glassui.app.status.StatusModel
import com.glassui.app.theme.Presets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-ldrtl-w411dp-h891dp-xhdpi")
class GlassBarTest {
    @get:Rule val compose = createComposeRule()

    private val opened = mutableListOf<PanelPage>()

    private var taken = 0

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        compose.setContent {
            Box(Modifier.height(24.dp).testTag("bar")) {
                GlassBar(Presets.CLEAR, StatusModel(), emptyList(), onTaken = { taken++ }) { opened += it }
            }
        }
        compose.onNodeWithTag("bar").performTouchInput(block)
        compose.waitForIdle()
    }

    @Test
    fun slowPullOpensOnce() {
        touch {
            down(Offset(width * 0.8f, 10f))
            repeat(8) { moveBy(Offset(0f, 40f)) }
            up()
        }
        assertEquals(listOf(PanelPage.CONTROLS), opened)
    }

    /** A quick flick can arrive as a touch and a release with nothing between them. */
    @Test
    fun flickWithoutMoveEventsStillOpens() {
        touch {
            down(Offset(width * 0.2f, 10f))
            updatePointerBy(0, Offset(0f, 300f))
            up()
        }
        assertEquals(listOf(PanelPage.NOTIFICATIONS), opened)
    }

    @Test
    fun tapAndSidewaysSwipeDoNothing() {
        touch {
            down(center)
            up()
            down(center)
            moveBy(Offset(300f, 45f))
            up()
        }
        assertEquals(emptyList<PanelPage>(), opened)
    }

    /** Android moves a quick swipe from the top to its own bar, and ours only sees a cancel. */
    @Test
    fun swipeTakenByTheSystemStillOpens() {
        touch {
            down(Offset(width * 0.8f, 10f))
            cancel()
        }
        assertEquals(listOf(PanelPage.CONTROLS), opened)
        assertEquals(1, taken)
    }

    @Test
    fun swipeTakenAfterOpeningIsReportedAndOpensOnce() {
        touch {
            down(Offset(width * 0.8f, 10f))
            moveBy(Offset(0f, 60f))
            cancel()
        }
        assertEquals(listOf(PanelPage.CONTROLS), opened)
        assertEquals(1, taken)
    }
}
