package com.glassui.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassui.app.overlay.OverlayState
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val blurSupported = getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    TrialScreen(
                        blurSupported = blurSupported,
                        onOpenAccessibility = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onOpenOverlay = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.fromParts("package", packageName, null),
                                ),
                            )
                        },
                        onOpenAppInfo = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null),
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrialScreen(
    blurSupported: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    val running by OverlayState.serviceRunning.collectAsState()
    val enabled by OverlayState.enabled.collectAsState()
    val alpha by OverlayState.barAlpha.collectAsState()
    val blur by OverlayState.blurDp.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.trial_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(if (running) R.string.service_on else R.string.service_off))
        Text(stringResource(if (blurSupported) R.string.blur_supported else R.string.blur_unsupported))
        if (!running) {
            Button(onClick = onOpenAccessibility, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_accessibility))
            }
            Text(stringResource(R.string.restricted_hint))
            OutlinedButton(onClick = onOpenAppInfo, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_app_info))
            }
        }
        OutlinedButton(onClick = onOpenOverlay, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.open_overlay_permission))
        }
        Text(stringResource(R.string.overlay_hint), style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.show_glass), Modifier.weight(1f))
            Switch(enabled, onCheckedChange = { OverlayState.enabled.value = it })
        }
        Text(stringResource(R.string.bar_opacity, (alpha * 100).roundToInt()))
        Slider(alpha, onValueChange = { OverlayState.barAlpha.value = it })
        Text(stringResource(R.string.blur_amount, blur.roundToInt()))
        Slider(blur, onValueChange = { OverlayState.blurDp.value = it }, valueRange = 0f..80f)
    }
}
