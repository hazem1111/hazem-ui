package com.glassui.app.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glassui.app.R

private val SetupStep.title
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.step_accessibility
        SetupStep.NOTIFICATIONS -> R.string.step_notifications
        SetupStep.WRITE_SETTINGS -> R.string.step_write_settings
        SetupStep.OVERLAY -> R.string.step_overlay
        SetupStep.BATTERY -> R.string.step_battery
        SetupStep.NAMES -> R.string.step_names
        SetupStep.SHIZUKU -> R.string.step_shizuku
    }

private val SetupStep.why
    get() = when (this) {
        SetupStep.ACCESSIBILITY -> R.string.step_accessibility_why
        SetupStep.NOTIFICATIONS -> R.string.step_notifications_why
        SetupStep.WRITE_SETTINGS -> R.string.step_write_settings_why
        SetupStep.OVERLAY -> R.string.step_overlay_why
        SetupStep.BATTERY -> R.string.step_battery_why
        SetupStep.NAMES -> R.string.step_names_why
        SetupStep.SHIZUKU -> R.string.step_shizuku_why
    }

@Composable
fun SetupScreen(granted: Set<SetupStep>, onRequest: (SetupStep) -> Unit, onOpenAppInfo: () -> Unit) {
    val next = nextStep(granted)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.titleLarge)
        if (next != null) Text(stringResource(R.string.setup_body))
        for (step in SetupStep.entries) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(step.title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(step.why), style = MaterialTheme.typography.bodySmall)
                }
                when {
                    step in granted -> Text(stringResource(R.string.granted), color = MaterialTheme.colorScheme.primary)
                    step == next -> Button({ onRequest(step) }) { Text(stringResource(R.string.turn_on)) }
                    else -> OutlinedButton({ onRequest(step) }) { Text(stringResource(R.string.turn_on)) }
                }
            }
        }
        if (next != null) {
            Text(stringResource(R.string.restricted_hint), style = MaterialTheme.typography.bodySmall)
            TextButton(onOpenAppInfo) { Text(stringResource(R.string.open_app_info)) }
        }
    }
}
