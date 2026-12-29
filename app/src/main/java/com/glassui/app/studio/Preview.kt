package com.glassui.app.studio

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glassui.app.R
import com.glassui.app.controls.Connections
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.DeviceKind
import com.glassui.app.controls.NameAccess
import com.glassui.app.controls.PairedDevice
import com.glassui.app.controls.QuickTile
import com.glassui.app.controls.WifiSpot
import com.glassui.app.notifications.GlassNotification
import com.glassui.app.notifications.NotificationGroup
import com.glassui.app.overlay.GlassBar
import com.glassui.app.panel.Backdrop
import com.glassui.app.panel.Panel
import com.glassui.app.panel.PanelEvent
import com.glassui.app.panel.PanelPage
import com.glassui.app.panel.PanelState
import com.glassui.app.status.StatusModel
import com.glassui.app.theme.GlassTheme
import kotlinx.coroutines.delay

/** What the preview phone is showing. */
class PreviewState {
    var page by mutableStateOf(PanelPage.CONTROLS)
    var open by mutableStateOf(true)
    var details by mutableStateOf<QuickTile?>(null)
    var charging by mutableStateOf(false)

    /** Counts requests to close the panel and open it again, to show a motion. */
    var replays by mutableStateOf(0)

    /** Counts requests to show the Wi-Fi card growing out of its button. */
    var cards by mutableStateOf(0)

    fun showCard() {
        cards++
    }
}

private val SampleConnections = Connections(
    NameAccess.ALLOWED, "Hazem Home", listOf(WifiSpot("Cafe Guest", 3), WifiSpot("Office 5G", 2)),
    NameAccess.ALLOWED,
    listOf(
        PairedDevice("Galaxy Buds2", DeviceKind.AUDIO, true), PairedDevice("GamePad", DeviceKind.GAMEPAD, false),
        PairedDevice("myChevrolet", DeviceKind.SCREEN, false),
    ),
)

private val PhoneWidth = 392.dp
private val BarHeight = 34.dp

/** The real bar and panel with sample data, drawn at a phone's size and scaled to fit. */
@Composable
fun Preview(theme: GlassTheme, state: PreviewState, height: Dp, modifier: Modifier = Modifier) {
    var controls by remember {
        mutableStateOf(
            ControlsState(setOf(QuickTile.WIFI, QuickTile.BLUETOOTH, QuickTile.DATA, QuickTile.LOCATION), 0.6f, 0.45f),
        )
    }
    val samples = sampleNotifications()
    var dismissed by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(dismissed) {
        // The samples come back, so that dismissing can be tried again.
        if (dismissed.isNotEmpty()) {
            delay(1_800)
            dismissed = emptySet()
        }
    }
    LaunchedEffect(state.cards) {
        if (state.cards == 0) return@LaunchedEffect
        state.details = null
        state.page = PanelPage.CONTROLS
        state.open = true
        delay(350)
        state.details = QuickTile.WIFI
    }
    LaunchedEffect(state.replays) {
        if (state.replays == 0) return@LaunchedEffect
        state.open = false
        state.details = null
        delay(380)
        state.open = true
    }
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(24.dp)).testTag("preview").scaledPhone()
            .background(Brush.linearGradient(listOf(Color(0xFF3F3A97), Color(0xFF8A4B8F), Color(0xFF0B0A26)))),
    ) {
        val status = StatusModel(if (state.charging) 82 else 78, state.charging, 4, 3)
        if (state.open) {
            // Kept apart from the bar below, which is not on the screen while the panel is open.
            Panel(
                PanelState(
                    page = state.page,
                    groups = samples.map { it.copy(items = it.items.filter { note -> note.key !in dismissed }) }
                        .filter { it.items.isNotEmpty() },
                    controls = controls,
                    status = status,
                    backdrop = Backdrop(luma = 0.33f),
                    connections = SampleConnections,
                    details = state.details,
                ),
                theme,
                { event ->
                    when (event) {
                        is PanelEvent.ShowPage -> state.page = event.page
                        is PanelEvent.Press -> controls = controls.copy(
                            active = controls.active.let { if (event.tile in it) it - event.tile else it + event.tile },
                        )
                        is PanelEvent.Brightness -> controls = controls.copy(brightness = event.fraction)
                        is PanelEvent.Volume -> controls = controls.copy(volume = event.fraction)
                        PanelEvent.ToggleMute -> controls = controls.copy(mediaMuted = !controls.mediaMuted)
                        is PanelEvent.Dismiss -> dismissed = dismissed + event.key
                        PanelEvent.ClearAll -> dismissed = samples.flatMap { it.items }.map { it.key }.toSet()
                        PanelEvent.Close -> state.open = false
                        is PanelEvent.Details -> state.details = event.tile
                        else -> Unit
                    }
                },
                barHeight = BarHeight,
            )
        } else {
            val hole = with(LocalDensity.current) {
                val side = 20.dp.roundToPx()
                val left = (PhoneWidth.roundToPx() - side) / 2
                val top = (BarHeight.roundToPx() - side) / 2
                Rect(left, top, left + side, top + side)
            }
            Box(Modifier.fillMaxWidth().height(BarHeight)) {
                GlassBar(theme, status, emptyList(), camera = hole) {
                    state.page = it
                    state.open = true
                }
                Box(Modifier.align(Alignment.Center).size(20.dp).background(Color.Black, CircleShape))
            }
        }
    }
}

/** Lays the content out as wide as a phone, then shrinks the picture to the space there is. */
private fun Modifier.scaledPhone() = layout { measurable, constraints ->
    val width = PhoneWidth.roundToPx()
    val scale = constraints.maxWidth / width.toFloat()
    val content = measurable.measure(Constraints.fixed(width, (constraints.maxHeight / scale).toInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        content.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun sampleNotifications(): List<NotificationGroup> {
    fun note(key: String, app: String, title: String, text: String, reply: Boolean = false) =
        GlassNotification(key, app, app, title, text, 0, true, false, app, reply)
    val family = stringResource(R.string.sample_family)
    val mail = stringResource(R.string.sample_mail)
    val photos = stringResource(R.string.sample_photos)
    return listOf(
        NotificationGroup(
            family,
            listOf(
                note("1", family, family, stringResource(R.string.sample_family_text), reply = true),
                note("2", family, family, stringResource(R.string.sample_family_more)),
            ),
        ),
        NotificationGroup(mail, listOf(note("3", mail, mail, stringResource(R.string.sample_mail_text)))),
        NotificationGroup(photos, listOf(note("4", photos, photos, stringResource(R.string.sample_photos_text)))),
    )
}
