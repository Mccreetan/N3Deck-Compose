package io.github.mccreetan.n3deck

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.ui.components.AppTab
import io.github.mccreetan.n3deck.ui.components.N3BottomBar
import io.github.mccreetan.n3deck.ui.screens.ActionEditorScreen
import io.github.mccreetan.n3deck.ui.screens.DashboardScreen
import io.github.mccreetan.n3deck.ui.screens.ScenesScreen
import io.github.mccreetan.n3deck.ui.screens.SettingsScreen
import io.github.mccreetan.n3deck.ui.screens.TemplatesScreen
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import io.github.mccreetan.n3deck.ui.theme.N3DeckTheme
import io.github.mccreetan.n3deck.usb.N3Session

class MainActivity : ComponentActivity() {
    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            (application as N3Application).runtime.onCameraPermissionResult(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            N3DeckTheme {
                N3DeckApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as N3Application
        app.runtime.cameraPermissionRequester = {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        app.runtime.refreshAccessibilityStatus()
        N3Session.refreshConnection()
    }

    override fun onPause() {
        (application as N3Application).runtime.cameraPermissionRequester = null
        super.onPause()
    }
}

/**
 * Single-activity shell: four tabs plus the full-height control editor sheet.
 * Each tab keeps its own scroll position while switching.
 */
@Composable
fun N3DeckApp(viewModel: DeckViewModel = viewModel()) {
    var tabName by rememberSaveable { mutableStateOf(AppTab.DECK.name) }
    val tab = runCatching { AppTab.valueOf(tabName) }.getOrDefault(AppTab.DECK)
    var editingControl by remember { mutableStateOf<ControlId?>(null) }
    val tabStates = rememberSaveableStateHolder()

    BackHandler(enabled = editingControl != null) { editingControl = null }
    BackHandler(enabled = editingControl == null && tab != AppTab.DECK) { tabName = AppTab.DECK.name }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(N3Colors.BgGlow, N3Colors.Bg, ComposeColor(0xFF060A10))
                )
            )
    ) {
        tabStates.SaveableStateProvider(tabName) {
            when (tab) {
                AppTab.DECK -> DashboardScreen(
                    viewModel = viewModel,
                    onEditControl = { editingControl = it },
                    modifier = Modifier.fillMaxSize()
                )
                AppTab.SCENES -> ScenesScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                AppTab.TEMPLATES -> TemplatesScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                AppTab.SETTINGS -> SettingsScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
            }
        }
        if (editingControl == null) {
            N3BottomBar(
                selected = tab,
                onSelect = { tabName = it.name },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    editingControl?.let { control ->
        ActionEditorScreen(
            viewModel = viewModel,
            control = control,
            onBack = { editingControl = null }
        )
    }
}
