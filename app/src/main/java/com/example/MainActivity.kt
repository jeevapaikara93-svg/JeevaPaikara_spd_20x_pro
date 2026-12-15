package com.example

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.OctapadViewModel
import com.example.ui.components.OctapadConsoleScreen
import com.example.ui.theme.PaikaraSpdTheme

class MainActivity : ComponentActivity() {

    private val viewModel: OctapadViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge()
        configureImmersiveLandscape()

        setContent {
            PaikaraSpdTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler(
                    enabled = uiState.isEditMode ||
                        uiState.showPatchBrowser ||
                        uiState.showSoundPicker ||
                        uiState.showSaveDialog ||
                        uiState.showBpmDialog ||
                        uiState.pendingImportedSample != null
                ) {
                    when {
                        uiState.pendingImportedSample != null -> viewModel.dismissPendingSampleDialog()
                        uiState.showSoundPicker -> viewModel.setShowSoundPicker(false)
                        uiState.showSaveDialog -> viewModel.setShowSaveDialog(false)
                        uiState.showBpmDialog -> viewModel.setShowBpmDialog(false)
                        uiState.showPatchBrowser -> viewModel.setShowPatchBrowser(false)
                        uiState.isEditMode -> viewModel.closeEditMode()
                    }
                }

                OctapadConsoleScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onStop() {
        viewModel.flushPendingSaves()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveLandscape()
        }
    }

    private fun configureImmersiveLandscape() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
