package com.glassui.app.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.app.R
import com.glassui.app.controls.Connections
import com.glassui.app.controls.DeviceKind
import com.glassui.app.controls.NameAccess
import com.glassui.app.controls.QuickTile
import com.glassui.app.icons.Glyph
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.status.WifiIcon
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.PopupStyle
import com.glassui.app.theme.accent
import com.glassui.app.theme.glass
import com.glassui.app.theme.glyphLook
import com.glassui.app.theme.inkOn

/** The buttons that open a card of their own. */
val QuickTile.hasPopup get() = this == QuickTile.WIFI || this == QuickTile.BLUETOOTH

/** Where each button is, so that its card can grow out of it. */
class PopupAnchors {
    val places = mutableStateMapOf<QuickTile, LayoutCoordinates>()

    /** The button whose place the card has taken. */
    var taken by mutableStateOf<QuickTile?>(null)
}

val LocalPopupAnchors = staticCompositionLocalOf<PopupAnchors?> { null }

/** Marks a button that a card can grow out of. It is invisible while the card stands in for it. */
@Composable
fun Modifier.popupAnchor(tile: QuickTile): Modifier {
    val anchors = LocalPopupAnchors.current
    if (anchors == null || !tile.hasPopup) return this
    return onGloballyPositioned { anchors.places[tile] = it }
        .graphicsLayer { alpha = if (anchors.taken == tile) 0f else 1f }
}

/** 0 without a card, 1 with it fully open. Lasts as long as the panel. */
@Composable
fun rememberPopupProgress(open: Boolean, theme: GlassTheme): Animatable<Float, *> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        val speed = theme.speed
        if (open) progress.animateTo(1f, spring(0.86f, 300f * speed * speed))
        else progress.animateTo(0f, tween((260 / speed).toInt()))
    }
    return progress
}

/** The card for [tile], over the panel's own content. */
@Composable
fun Popup(
    tile: QuickTile?,
    progress: Animatable<Float, *>,
    anchors: PopupAnchors,
    state: PanelState,
    theme: GlassTheme,
    ink: Color,
    topInset: Dp,
    bottomInset: Dp,
    onEvent: (PanelEvent) -> Unit,
) {
    // The card needs to know what it was while it goes away.
    var last by remember { mutableStateOf<QuickTile?>(null) }
    var from by remember { mutableStateOf<Rect?>(null) }
    var self by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val visible = tile != null || progress.value > 0.001f
    Box(Modifier.fillMaxSize().onPlaced { self = it }) {
        LaunchedEffect(tile, self) {
            val own = self ?: return@LaunchedEffect
            if (tile == null) return@LaunchedEffect
            from = anchors.places[tile]?.takeIf { it.isAttached }?.let { own.localBoundingBoxOf(it, clipBounds = false) }
            last = tile
        }
        val grows = theme.popup == PopupStyle.GROW && from != null
        anchors.taken = last.takeIf { visible && grows }
        val shown = last
        if (!visible || shown == null) return@Box
        Card(shown, from.takeIf { grows }, progress, state, theme, ink, topInset, bottomInset, tile != null, onEvent)
    }
}

@Composable
private fun Card(
    tile: QuickTile, from: Rect?, progress: Animatable<Float, *>, state: PanelState, theme: GlassTheme,
    ink: Color, topInset: Dp, bottomInset: Dp, open: Boolean, onEvent: (PanelEvent) -> Unit,
) = BoxWithConstraints(
    Modifier.fillMaxSize()
        .pointerInput(Unit) { detectTapGestures { onEvent(PanelEvent.Details(null)) } }
        // Nothing below the card may move while it is open.
        .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume() } },
) {
    val density = LocalDensity.current
    val width = minOf(maxWidth - 36.dp, 480.dp)
    val left = (maxWidth - width) / 2
    val top = maxOf(maxHeight * 0.27f, topInset + 84.dp)
    val height = maxOf(maxHeight * 0.55f, 300.dp).coerceAtMost(maxHeight - top - bottomInset - 12.dp)
        .coerceAtLeast(120.dp)
    val target = with(density) { Rect(left.toPx(), top.toPx(), (left + width).toPx(), (top + height).toPx()) }
    val part = progress.value
    val shape = RoundedCornerShape(theme.cornerDp.dp + 6.dp)
    /** Positions here are absolute, the same in both writing directions. */
    fun Modifier.at(rect: Rect) = with(density) {
        this@at.absoluteOffset(rect.left.toDp(), rect.top.toDp())
            .size(rect.width.coerceAtLeast(1f).toDp(), rect.height.coerceAtLeast(1f).toDp())
    }
    val whole = if (from != null) Modifier else Modifier.graphicsLayer {
        alpha = part.coerceIn(0f, 1f)
        if (theme.popup == PopupStyle.RISE) translationY = (1f - part) * size.height * 0.35f
        else {
            scaleX = 0.82f + 0.18f * part
            scaleY = scaleX
        }
    }
    Box(whole.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val now = if (from == null) target else lerp(from, target, part)
        Box(
            Modifier.at(now).glass(theme, shape)
                .pointerInput(Unit) { detectTapGestures { } }.testTag("popup"),
        )
        if (from != null && part < 0.4f) {
            // The button itself travels with the card for a moment.
            Row(
                Modifier.at(Rect(now.left, now.center.y - from.height / 2, now.right, now.center.y + from.height / 2))
                    .graphicsLayer { alpha = (1f - part / 0.4f).coerceIn(0f, 1f) }.padding(horizontal = 9.dp),
                Arrangement.spacedBy(9.dp), Alignment.CenterVertically,
            ) {
                val on = tile in state.controls.active
                Box(
                    Modifier.size(46.dp).clip(CircleShape)
                        .background(if (on) theme.accent else Color(0xFF0A0A28).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    val look = theme.glyphLook.copy(gradientEnd = null)
                    GlyphIcon(tile.glyph, if (on) inkOn(theme.accentArgb) else ink, 27.dp, look = look)
                }
                Text(
                    stringResource(tile.label), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Clip, softWrap = false,
                )
            }
        }
        val content = if (from == null) 1f else ((part - 0.35f) / 0.6f).coerceIn(0f, 1f)
        if (content == 0f) return@Box
        Text(
            stringResource(tile.label),
            Modifier.fillMaxWidth().offset(y = top - 66.dp).graphicsLayer { alpha = content }.semantics { heading() },
            color = ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        CardContent(tile, state, theme, ink, open, onEvent, Modifier.at(target).graphicsLayer { alpha = content })
    }
}

@Composable
private fun CardContent(
    tile: QuickTile, state: PanelState, theme: GlassTheme, ink: Color, open: Boolean,
    onEvent: (PanelEvent) -> Unit, modifier: Modifier,
) = Column(modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)) {
    val on = tile in state.controls.active
    val emit = { event: PanelEvent -> if (open) onEvent(event) }
    val name = stringResource(tile.label)
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(if (on) R.string.turned_on else R.string.turned_off), Modifier.weight(1f),
            color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
        )
        Switch(
            on, { emit(PanelEvent.Press(tile)) }, Modifier.semantics { contentDescription = name },
            colors = SwitchDefaults.colors(
                checkedTrackColor = theme.accent, checkedThumbColor = inkOn(theme.accentArgb),
                uncheckedTrackColor = Color.Black.copy(alpha = 0.25f), uncheckedThumbColor = ink.copy(alpha = 0.8f),
                uncheckedBorderColor = ink.copy(alpha = 0.4f),
            ),
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.2f)))
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        if (!on) return@Column
        val settings = { emit(PanelEvent.LongPress(tile)) }
        if (tile == QuickTile.WIFI) {
            Networks(state.connections, state.status.wifiLevel, theme, ink, { emit(PanelEvent.AllowNames) }, settings)
        } else Devices(state.connections, theme, ink, { emit(PanelEvent.AllowNames) }, settings)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CardButton(R.string.details, ink) { emit(PanelEvent.LongPress(tile)) }
        Box(Modifier.size(1.dp, 18.dp).background(ink.copy(alpha = 0.3f)))
        CardButton(R.string.done, ink) { emit(PanelEvent.Details(null)) }
    }
}

@Composable
private fun Networks(
    names: Connections, level: Int?, theme: GlassTheme, ink: Color, onAllow: () -> Unit, onPick: () -> Unit,
) {
    Section(R.string.current_network, ink)
    if (level == null) Note(R.string.no_network, ink)
    else Line(
        names.network ?: stringResource(R.string.tile_wifi), stringResource(R.string.connected), ink, onPick,
    ) { WifiIcon(level, theme.net, theme.accent) }
    when (names.wifiAccess) {
        NameAccess.NEEDS_PERMISSION -> Allow(R.string.allow_wifi_names, theme, ink, onAllow)
        NameAccess.LOCATION_OFF -> Note(R.string.location_off, ink)
        NameAccess.ALLOWED -> {
            Section(R.string.other_networks, ink)
            if (names.spots.isEmpty()) Note(R.string.no_networks, ink)
            for (spot in names.spots) Line(spot.name, null, ink, onPick) { WifiIcon(spot.level, theme.net, ink) }
        }
    }
}

@Composable
private fun Devices(names: Connections, theme: GlassTheme, ink: Color, onAllow: () -> Unit, onPick: () -> Unit) {
    Section(R.string.paired_devices, ink)
    if (names.bluetoothAccess != NameAccess.ALLOWED) return Allow(R.string.allow_device_names, theme, ink, onAllow)
    if (names.devices.isEmpty()) Note(R.string.no_devices, ink)
    for (device in names.devices) {
        val state = if (device.connected) stringResource(R.string.connected) else null
        Line(device.name, state, ink, onPick) {
            val glyph = when (device.kind) {
                DeviceKind.AUDIO -> Glyph.HEADPHONES
                DeviceKind.GAMEPAD -> Glyph.GAMEPAD
                DeviceKind.SCREEN -> Glyph.DEVICES
                DeviceKind.OTHER -> Glyph.BLUETOOTH
            }
            GlyphIcon(glyph, if (device.connected) theme.accent else ink, 24.dp, look = theme.glyphLook)
        }
    }
}

@Composable
private fun Section(label: Int, ink: Color) = Text(
    stringResource(label), Modifier.padding(top = 6.dp, bottom = 4.dp), color = ink.copy(alpha = 0.85f),
    fontSize = 14.sp, fontWeight = FontWeight.Medium,
)

@Composable
private fun Note(label: Int, ink: Color) =
    Text(stringResource(label), Modifier.padding(vertical = 8.dp), color = ink, fontSize = 14.sp, lineHeight = 20.sp)

@Composable
private fun Allow(why: Int, theme: GlassTheme, ink: Color, onAllow: () -> Unit) {
    Note(why, ink)
    Text(
        stringResource(R.string.allow_names),
        Modifier.clip(CircleShape).background(theme.accent).clickable(onClick = onAllow)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        color = inkOn(theme.accentArgb), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun Line(
    name: String, note: String?, ink: Color, onClick: () -> Unit, icon: @Composable () -> Unit,
) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
        .heightIn(min = 52.dp).padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) { icon() }
    Spacer(Modifier.width(12.dp))
    Column {
        Text(
            name, color = ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (note != null) Text(note, color = ink.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun RowScope.CardButton(label: Int, ink: Color, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    Box(
        Modifier.weight(1f).height(48.dp).clip(CircleShape).clickable(touch, ripple()) { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(stringResource(label), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}
