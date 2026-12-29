package com.glassui.app

import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glassui.app.setup.SetupScreen
import com.glassui.app.setup.SetupStep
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
        if (savedInstanceState == null) onNewIntent(intent)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(ALLOW_NAMES, false)) request(this, SetupStep.NAMES)
    }

    companion object {
        private const val ALLOW_NAMES = "allow_names"

        /** Opens the app and asks for what the names of networks and devices need. */
        fun allowNames(context: Context): Intent = Intent(context, MainActivity::class.java)
            .putExtra(ALLOW_NAMES, true)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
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
    val designs by store.designs.collectAsStateWithLifecycle(emptyList())
    val setup = @Composable { SetupScreen(granted, { request(context, it) }, { openAppInfo(context) }) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Toggle(R.string.show_glass, enabled) { on -> scope.launch { store.setEnabled(on) } }
        // Whatever still needs the user comes first.
        if (nextStep(granted) != null) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) { setup() }
        } else {
            (edited ?: saved)?.let { theme ->
                StudioScreen(
                    theme, designs, { edited = it }, { scope.launch { store.saveDesigns(it) } },
                    Modifier.weight(1f), setup,
                )
            }
        }
    }
}
