package com.hyperdroid.launcher

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hyperdroid.launcher.ui.DesktopScreen
import com.hyperdroid.launcher.ui.DesktopViewModel
import com.hyperdroid.launcher.ui.components.ContextMenuTarget
import com.hyperdroid.launcher.ui.theme.HyperDroidTheme

class MainActivity : ComponentActivity() {

    private val desktopViewModel: DesktopViewModel by viewModels()
    private var activeContextMenu by mutableStateOf<ContextMenuTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureImmersiveDesktopWindow()

        // Home launchers must not exit on Back; instead dismiss open menus/windows
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (activeContextMenu != null) {
                        activeContextMenu = null
                    } else {
                        desktopViewModel.showDesktop()
                    }
                }
            }
        )

        setContent {
            val uiState by desktopViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.windowBrightnessOverride) {
                val attrs = window.attributes
                attrs.screenBrightness = uiState.windowBrightnessOverride
                    ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = attrs
            }

            HyperDroidTheme {
                DesktopScreen(
                    viewModel = desktopViewModel,
                    contextMenuTarget = activeContextMenu,
                    onContextMenuChange = { activeContextMenu = it }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        configureImmersiveDesktopWindow()
        desktopViewModel.refreshSystemPermissions()
    }

    private fun configureImmersiveDesktopWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
