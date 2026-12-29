package com.glassui.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glassui.app.setup.SetupScreen
import com.glassui.app.setup.grantedSteps
import com.glassui.app.setup.nextStep
import com.glassui.app.setup.openAppInfo
import com.glassui.app.setup.request
import com.glassui.app.studio.StudioScreen
import com.glassui.app.studio.Toggle
import com.glassui.app.theme.GlassTheme
import com.glassui.app.theme.ThemeStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // This screen is always dark, whatever the phone's own mode is.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        val store = ThemeStore.of(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { MainScreen(store) }
            }
        }
    }
}

@Composable
private fun MainScreen(store: ThemeStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var granted by remember { mutableStateOf(grantedSteps(context)) }
    LifecycleResumeEffect(Unit) {
        granted = grantedSteps(context)
        onPauseOrDispose { }
    }
    val enabled by store.enabled.collectAsStateWithLifecycle(true)
    val saved by store.theme.collectAsStateWithLifecycle(null)
    // Edits show at once and are saved when the slider rests.
    var edited by remember { mutableStateOf<GlassTheme?>(null) }
    LaunchedEffect(edited) {
        delay(150)
        edited?.let { store.save(it) }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Toggle(R.string.show_glass, enabled) { on -> scope.launch { store.setEnabled(on) } }
        val setup = @Composable {
            SetupScreen(granted, { request(context, it) }, { openAppInfo(context) })
        }
        val studio = @Composable {
            (edited ?: saved)?.let { theme -> StudioScreen(theme) { edited = it } }
        }
        // Whatever still needs the user comes first.
        if (nextStep(granted) != null) setup() else studio()
        HorizontalDivider()
        if (nextStep(granted) != null) studio() else setup()
    }
}
