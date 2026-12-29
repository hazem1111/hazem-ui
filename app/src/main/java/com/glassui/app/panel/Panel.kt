package com.glassui.app.panel

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.app.R
import com.glassui.app.controls.Connections
import com.glassui.app.controls.ControlsState
import com.glassui.app.controls.QuickTile
import com.glassui.app.notifications.NotificationGroup
import com.glassui.app.status.StatusBar
import com.glassui.app.status.StatusModel
import com.glassui.app.status.currentTime
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.HeaderStyle
import com.glassui.app.theme.OpenStyle
import com.glassui.app.theme.PageStyle
import com.glassui.app.theme.readableLook
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class PanelPage {
    CONTROLS, NOTIFICATIONS;

    fun other() = if (this == CONTROLS) NOTIFICATIONS else CONTROLS
}

sealed interface PanelEvent {
    data class Press(val tile: QuickTile) : PanelEvent
    data class LongPress(val tile: QuickTile) : PanelEvent
    data class Brightness(val fraction: Float) : PanelEvent
    data class Volume(val fraction: Float) : PanelEvent
    data object ToggleMute : PanelEvent
    data class Open(val key: String) : PanelEvent
    data class Dismiss(val key: String) : PanelEvent
    data class Reply(val key: String) : PanelEvent
    data object ClearAll : PanelEvent
    /** Opens the card of a button, or closes it with null. */
    data class Details(val tile: QuickTile?) : PanelEvent

    /** The user wants to see the names of networks and devices. */
    data object AllowNames : PanelEvent
    data class ShowPage(val page: PanelPage) : PanelEvent
    data object Close : PanelEvent
}

/** What is behind the glass when the system cannot blur the window itself. */
data class Backdrop(val image: ImageBitmap? = null, val luma: Float? = null, val blurred: Boolean = true)

data class PanelState(
    val page: PanelPage = PanelPage.CONTROLS,
    val shown: Boolean = true,
    val groups: List<NotificationGroup> = emptyList(),
    val notificationsReady: Boolean = true,
    val controls: ControlsState = ControlsState(),
    val status: StatusModel = StatusModel(),
    val backdrop: Backdrop = Backdrop(),
    val connections: Connections = Connections(),
    /** The button whose card is open. */
    val details: QuickTile? = null,
)

private val CloseSwipe = 48.dp
private val PageSwipe = 56.dp

/** The full-screen glass sheet. It holds one page at a time: the icons or the notifications. */
@Composable
fun Panel(
    state: PanelState,
    theme: GlassTheme,
    onEvent: (PanelEvent) -> Unit,
    modifier: Modifier = Modifier,
    barHeight: Dp = 32.dp,
    bottomInset: Dp = 0.dp,
) {
    val look = readableLook(theme, state.backdrop.luma, state.backdrop.blurred)
    val ink = if (look.darkText) Color(0xFF14161F) else Color.White
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state.shown, theme.open) {
        if (state.shown) {
            val speed = theme.speed
            if (theme.open == OpenStyle.SPRING) progress.animateTo(1f, spring(0.82f, 380f * speed * speed))
            else progress.animateTo(1f, tween((420 / speed).toInt(), easing = EaseOutCubic))
        }
        else progress.animateTo(0f, tween(PANEL_EXIT_MS))
    }
    val pours = theme.open == OpenStyle.POUR
    val anchors = remember { PopupAnchors() }
    val card = rememberPopupProgress(state.details != null, theme)
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pull = remember { Pull(scope) }
    Box(
        modifier.fillMaxSize().panelGestures(state.page, pull, onEvent)
            .then(if (pours) Modifier.pouring { progress.value } else Modifier),
    ) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (pours) 1f else progress.value.coerceIn(0f, 1f) }) {
            state.backdrop.image?.let {
                Image(
                    it, null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Low,
                )
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = look.dim)))
        }
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                if (!pours) alpha = progress.value.coerceIn(0f, 1f)
                if (theme.open == OpenStyle.SPRING) translationY = (progress.value - 1f) * 72.dp.toPx()
                if (theme.open == OpenStyle.ZOOM) {
                    scaleX = 1.12f - 0.12f * progress.value
                    scaleY = scaleX
                }
            },
        ) {
            Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.Center) {
                StatusBar(state.status, theme, color = ink)
            }
            Column(
                // Everything but the status line makes room for a card.
                Modifier.weight(1f).graphicsLayer { alpha = 1f - card.value.coerceIn(0f, 1f) }
                    .then(if (state.details != null) Modifier.clearAndSetSemantics { } else Modifier),
            ) {
                if (theme.header != HeaderStyle.NONE) Header(theme, state.groups.sumOf { it.items.size }, ink)
                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)) {
                    val entrance = Entrance(theme.enter, theme.speed, state.shown)
                    CompositionLocalProvider(LocalEntrance provides entrance, LocalPopupAnchors provides anchors) {
                        Pages(state.page, theme, pull) { page ->
                            when (page) {
                                PanelPage.CONTROLS -> ControlsPage(
                                    state.controls, state.status.wifiLevel != null, state.connections.network,
                                    theme, ink, onEvent,
                                )
                                PanelPage.NOTIFICATIONS ->
                                    NotificationsPage(state.groups, state.notificationsReady, theme, ink, onEvent)
                            }
                        }
                    }
                }
                Footer(state.page, ink) {
                    // The dots are in reading order, so the page moves away from the one that was tapped.
                    if (it is PanelEvent.ShowPage) {
                        pull.direction = if ((it.page == PanelPage.NOTIFICATIONS) == rtl) 1 else -1
                    }
                    onEvent(it)
                }
                Box(Modifier.height(bottomInset + 10.dp))
            }
        }
        Box(Modifier.graphicsLayer { alpha = if (pours) 1f else progress.value.coerceIn(0f, 1f) }) {
            Popup(state.details, card, anchors, state, theme, ink, barHeight, bottomInset, onEvent)
        }
    }
}

/** How far a finger has pulled the page sideways. */
private class Pull(private val scope: CoroutineScope) {
    val offset = Animatable(0f)

    /** The side the next page comes from: 1 moves everything to the right, -1 to the left. */
    var direction = 1

    fun by(x: Float) {
        scope.launch { offset.snapTo(offset.value + x * 0.6f) }
    }

    fun release() {
        scope.launch { offset.animateTo(0f, spring(1f, 400f)) }
    }
}

@Composable
private fun Pages(page: PanelPage, theme: GlassTheme, pull: Pull, content: @Composable (PanelPage) -> Unit) {
    if (theme.pages == PageStyle.NONE) return content(page)
    val slides = theme.pages == PageStyle.SLIDE
    val time = (280 / theme.speed).toInt()
    AnimatedContent(
        page,
        Modifier.fillMaxSize().graphicsLayer {
            if (!slides) return@graphicsLayer
            translationX = pull.offset.value
            alpha = 1f - (abs(translationX) / size.width * 1.4f).coerceAtMost(0.7f)
        },
        transitionSpec = {
            val enter = fadeIn(tween(time))
            val exit = fadeOut(tween(time / 2))
            val side = pull.direction
            if (slides) {
                (enter + slideInHorizontally(tween(time, easing = EaseOutCubic)) { -side * it / 4 }) togetherWith
                    (exit + slideOutHorizontally(tween(time, easing = EaseOutCubic)) { side * it / 3 }) using null
            } else enter togetherWith exit using null
        },
        label = "page",
    ) { content(it) }
}

const val PANEL_EXIT_MS = 160

@Composable
private fun Header(theme: GlassTheme, waiting: Int, ink: Color) = Row(
    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    if (theme.header == HeaderStyle.CLOCK) {
        Text(currentTime(theme.clockFont), color = ink, fontSize = 40.sp, fontWeight = FontWeight.Light)
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
        Text(SimpleDateFormat(pattern, Locale.getDefault()).format(Date()), color = ink, fontSize = 14.sp)
    } else {
        val morning = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) in 4..11
        Text(
            stringResource(if (morning) R.string.morning else R.string.evening),
            color = ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
        )
        Text(
            if (waiting == 0) stringResource(R.string.no_notifications)
            else stringResource(R.string.waiting_count, waiting.toString()),
            color = ink, fontSize = 14.sp,
        )
    }
}

/** Swipe up or tap an empty place to close, swipe sideways to change page. */
@Composable
private fun Modifier.panelGestures(page: PanelPage, pull: Pull, onEvent: (PanelEvent) -> Unit): Modifier {
    val currentPage by rememberUpdatedState(page)
    val emit by rememberUpdatedState(onEvent)
    return this
        .pointerInput(Unit) { detectTapGestures { emit(PanelEvent.Close) } }
        .pointerInput(Unit) {
            var x = 0f
            var y = 0f
            var fired = false
            detectDragGestures(
                onDragStart = {
                    x = 0f
                    y = 0f
                    fired = false
                },
                onDragEnd = pull::release,
                onDragCancel = pull::release,
            ) { _, drag ->
                x += drag.x
                y += drag.y
                if (fired) return@detectDragGestures
                if (abs(x) > abs(y)) pull.by(drag.x)
                if (y < -CloseSwipe.toPx() && abs(y) > abs(x)) {
                    fired = true
                    emit(PanelEvent.Close)
                } else if (abs(x) > PageSwipe.toPx() && abs(x) > abs(y)) {
                    fired = true
                    pull.direction = if (x > 0) 1 else -1
                    pull.release()
                    emit(PanelEvent.ShowPage(currentPage.other()))
                }
            }
        }
}

@Composable
private fun Footer(page: PanelPage, ink: Color, onEvent: (PanelEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Dot(R.string.page_controls, page == PanelPage.CONTROLS, ink) {
            onEvent(PanelEvent.ShowPage(PanelPage.CONTROLS))
        }
        Dot(R.string.page_notifications, page == PanelPage.NOTIFICATIONS, ink) {
            onEvent(PanelEvent.ShowPage(PanelPage.NOTIFICATIONS))
        }
    }
}

@Composable
private fun Dot(label: Int, on: Boolean, ink: Color, onClick: () -> Unit) {
    val name = stringResource(label)
    Box(
        Modifier
            .size(48.dp, 36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = name
                selected = on
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(7.dp)
                .width(if (on) 22.dp else 7.dp)
                .background(ink.copy(alpha = if (on) 1f else 0.5f), CircleShape),
        )
    }
}
