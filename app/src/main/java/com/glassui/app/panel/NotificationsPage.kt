package com.glassui.app.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.app.R
import com.glassui.app.notifications.GlassNotification
import com.glassui.app.notifications.NotificationGroup
import com.glassui.app.status.NotificationIcon
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.glass
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch

private val DismissDistance = 96.dp

@Composable
fun NotificationsPage(
    groups: List<NotificationGroup>,
    ready: Boolean,
    theme: GlassTheme,
    ink: Color,
    onEvent: (PanelEvent) -> Unit,
) {
    if (groups.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(if (ready) R.string.no_notifications else R.string.notifications_off),
                Modifier.glass(theme, RoundedCornerShape(theme.cornerDp.dp)).padding(20.dp),
                color = ink, fontSize = 16.sp, textAlign = TextAlign.Center,
            )
        }
        return
    }
    var expanded by remember { mutableStateOf(emptySet<String>()) }
    val list = rememberLazyListState()
    LazyColumn(
        Modifier.fillMaxSize(),
        list,
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        // While everything fits, vertical drags belong to the panel, which closes on a swipe up.
        userScrollEnabled = list.canScrollForward || list.canScrollBackward,
    ) {
        for (group in groups) {
            val open = group.packageName in expanded
            val shown = if (open) group.items else group.items.take(1)
            items(shown, key = { it.key }) { item ->
                val first = item.key == group.items.first().key
                NotificationCard(
                    item, theme, ink, onEvent,
                    Modifier.animateItem(),
                    toggleLabel = when {
                        !first || group.items.size < 2 -> null
                        open -> stringResource(R.string.show_less)
                        else -> stringResource(R.string.more_count, group.items.size - 1)
                    },
                    onToggle = {
                        expanded = if (open) expanded - group.packageName else expanded + group.packageName
                    },
                )
            }
        }
        if (groups.any { group -> group.items.any { it.clearable } }) {
            item(key = "clear-all") {
                Box(Modifier.fillMaxWidth().animateItem(), contentAlignment = Alignment.Center) {
                    Chip(stringResource(R.string.clear_all), theme, ink) { onEvent(PanelEvent.ClearAll) }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: GlassNotification,
    theme: GlassTheme,
    ink: Color,
    onEvent: (PanelEvent) -> Unit,
    modifier: Modifier,
    toggleLabel: String?,
    onToggle: () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { DismissDistance.toPx() }
    val clear = stringResource(R.string.clear_all)
    Row(
        modifier
            .testTag("notification")
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offset.value
                alpha = 1f - (abs(offset.value) / (limit * 4)).coerceAtMost(0.8f)
            }
            .draggable(
                rememberDraggableState { delta ->
                    // A notification that cannot be cleared moves a little, to show it is held.
                    scope.launch { offset.snapTo(offset.value + if (item.clearable) delta else delta * 0.2f) }
                },
                Orientation.Horizontal,
                onDragStopped = {
                    if (item.clearable && abs(offset.value) > limit) {
                        offset.animateTo(sign(offset.value) * limit * 5, tween(180))
                        onEvent(PanelEvent.Dismiss(item.key))
                    } else {
                        offset.animateTo(0f, spring(dampingRatio = 0.6f))
                    }
                },
            )
            .glass(theme, RoundedCornerShape(theme.cornerDp.dp))
            .clickable { onEvent(PanelEvent.Open(item.key)) }
            .semantics {
                if (item.clearable) {
                    customActions = listOf(
                        CustomAccessibilityAction(clear) {
                            onEvent(PanelEvent.Dismiss(item.key))
                            true
                        },
                    )
                }
            }
            .padding(13.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(appColor(item.packageName)),
            contentAlignment = Alignment.Center,
        ) {
            if (item.icon != null) NotificationIcon(item.icon, Color.White, 22.dp)
            else Text(item.appName.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title, Modifier.weight(1f), color = ink, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (item.title != item.appName) {
                    Text(
                        item.appName, Modifier.padding(start = 8.dp), color = ink.copy(alpha = 0.8f),
                        fontSize = 11.5.sp, maxLines = 1,
                    )
                }
            }
            if (item.text.isNotBlank()) {
                Text(
                    item.text, color = ink.copy(alpha = 0.92f), fontSize = 14.sp, lineHeight = 19.sp,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.canReply || toggleLabel != null) {
                Row(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.canReply) {
                        Chip(stringResource(R.string.reply), theme, ink) { onEvent(PanelEvent.Reply(item.key)) }
                    }
                    if (toggleLabel != null) Chip(toggleLabel, theme, ink, onToggle)
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, theme: GlassTheme, ink: Color, onClick: () -> Unit) = Text(
    text,
    Modifier.glass(theme, RoundedCornerShape(50)).clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 9.dp),
    color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium,
)

/** Notifications rarely carry their app's colour, so each app gets a steady one of its own. */
private fun appColor(packageName: String): Color =
    Color.hsl((packageName.hashCode().mod(360)).toFloat(), saturation = 0.55f, lightness = 0.42f)
