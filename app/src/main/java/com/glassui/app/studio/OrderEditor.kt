package com.glassui.app.studio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.glassui.app.R
import com.glassui.app.controls.QuickTile
import com.glassui.app.icons.GlyphIcon
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.TileLayout
import com.glassui.app.theme.glyphLook
import com.glassui.app.theme.hideTile
import com.glassui.app.theme.moveTile
import com.glassui.app.theme.showTile

private const val COLUMNS = 4
private val CellHeight = 78.dp

/** Every shown icon in its place: hold one and drag it, or tap it and use the buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderEditor(theme: GlassTheme, onChange: (GlassTheme) -> Unit) {
    var chosen by remember { mutableStateOf<QuickTile?>(null) }
    var dragged by remember { mutableStateOf<QuickTile?>(null) }
    val current by rememberUpdatedState(theme)
    val change by rememberUpdatedState(onChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.order_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.order_help), style = MaterialTheme.typography.bodySmall)
        Column(
            Modifier.fillMaxWidth().testTag("order").pointerInput(rtl) {
                fun indexAt(at: Offset): Int {
                    val x = (at.x / (size.width / COLUMNS)).toInt().coerceIn(0, COLUMNS - 1)
                    val row = (at.y / CellHeight.toPx()).toInt().coerceAtLeast(0)
                    return row * COLUMNS + if (rtl) COLUMNS - 1 - x else x
                }
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragged = current.tiles.getOrNull(indexAt(it))
                        if (dragged != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        chosen = dragged
                    },
                    onDragEnd = { dragged = null },
                    onDragCancel = { dragged = null },
                ) { touch, _ ->
                    touch.consume()
                    val from = current.tiles.indexOf(dragged ?: return@detectDragGesturesAfterLongPress)
                    val to = indexAt(touch.position).coerceAtMost(current.tiles.lastIndex)
                    if (from >= 0 && from != to) change(current.moveTile(from, to))
                }
            },
        ) {
            val always = if (theme.layout == TileLayout.GROUP) 2 + theme.columns * 2 else theme.tiles.size
            theme.tiles.chunked(COLUMNS).forEachIndexed { row, tiles ->
                Row {
                    tiles.forEachIndexed { column, tile ->
                        val index = row * COLUMNS + column
                        Cell(
                            tile, theme, large = index < 2, always = index < always, chosen = tile == chosen,
                            lifted = tile == dragged, Modifier.weight(1f),
                        ) { chosen = if (chosen == tile) null else tile }
                    }
                    repeat(COLUMNS - tiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        val index = theme.tiles.indexOf(chosen)
        val name = if (index >= 0) stringResource(theme.tiles[index].label) else ""
        // The row keeps its place, so that choosing an icon does not move what is below.
        Row(
            Modifier.height(48.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (index < 0) return@Row
            Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Action(R.string.order_earlier, name, index > 0) { onChange(theme.moveTile(index, index - 1)) }
            Action(R.string.order_later, name, index < theme.tiles.lastIndex) {
                onChange(theme.moveTile(index, index + 1))
            }
            Action(R.string.order_hide, name, true) { onChange(theme.hideTile(theme.tiles[index])) }
        }
        val hidden = QuickTile.entries - theme.tiles.toSet()
        if (hidden.isNotEmpty()) {
            Text(stringResource(R.string.order_hidden), style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (tile in hidden) {
                    AssistChip(
                        { onChange(theme.showTile(tile)) },
                        { Text(stringResource(tile.label)) },
                        leadingIcon = {
                            GlyphIcon(tile.glyph, MaterialTheme.colorScheme.onSurface, 18.dp, look = theme.glyphLook)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Action(label: Int, tile: String, enabled: Boolean, onClick: () -> Unit) {
    val text = stringResource(label)
    OutlinedButton(onClick, Modifier.semantics { contentDescription = "$text $tile" }, enabled) { Text(text) }
}

@Composable
private fun Cell(
    tile: QuickTile, theme: GlassTheme, large: Boolean, always: Boolean, chosen: Boolean, lifted: Boolean,
    modifier: Modifier, onClick: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (lifted) 1.14f else 1f, label = "lift")
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .height(CellHeight)
            .padding(3.dp)
            .scale(scale)
            .clip(shape)
            .background(if (chosen || lifted) colours.secondaryContainer else colours.surfaceVariant.copy(alpha = 0.45f))
            .then(if (large) Modifier.border(1.5.dp, colours.primary, shape) else Modifier)
            .clickable(onClick = onClick)
            .semantics { selected = chosen }
            .alpha(if (always) 1f else 0.6f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            GlyphIcon(tile.glyph, colours.onSurface, 27.dp, look = theme.glyphLook)
        }
        Text(
            stringResource(tile.label), Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
