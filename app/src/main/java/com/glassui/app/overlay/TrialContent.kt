package com.glassui.app.overlay

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassui.app.R
import java.util.Date
import kotlinx.coroutines.delay

private val SwipeThreshold = 24.dp
private val Tint = Color(0xFF16203A)

/** Calls [onSwipe] once per gesture when it travels past the threshold in the wanted direction. */
private fun Modifier.onVerticalSwipe(down: Boolean, onSwipe: () -> Unit) = pointerInput(down) {
    var travelled = 0f
    var fired = false
    detectVerticalDragGestures(
        onDragStart = {
            travelled = 0f
            fired = false
        },
    ) { _, amount ->
        travelled += if (down) amount else -amount
        if (!fired && travelled >= SwipeThreshold.toPx()) {
            fired = true
            onSwipe()
        }
    }
}

/** Trial status bar: enough to see whether it hides the system icons. */
@Composable
fun TrialBar(onSwipeDown: () -> Unit) {
    val alpha by OverlayState.barAlpha.collectAsState()
    val context = LocalContext.current
    val time by produceState("") {
        while (true) {
            value = DateFormat.getTimeFormat(context).format(Date())
            delay(1_000)
        }
    }
    Row(
        Modifier
            .fillMaxSize()
            .background(Tint.copy(alpha = alpha))
            .onVerticalSwipe(down = true, onSwipeDown)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(time, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.app_name), color = Color.White, fontSize = 13.sp)
    }
}

/** Trial panel: an empty glass sheet. */
@Composable
fun TrialPanel(onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f)),
                ),
            )
            .onVerticalSwipe(down = false, onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.trial_panel_title),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.trial_panel_hint), color = Color.White)
            Button(onClick = onClose) { Text(stringResource(R.string.close)) }
        }
    }
}
