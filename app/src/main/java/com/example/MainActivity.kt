package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.InAppWebPreviewScreen
import com.example.ui.screens.LauncherScreen
import com.example.ui.theme.PiDeckTheme
import com.example.ui.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val launcherViewModel: LauncherViewModel = viewModel()
            val uiState by launcherViewModel.uiState.collectAsStateWithLifecycle()

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                launcherViewModel.refreshCompanionStatus()
            }

            PiDeckTheme(themeMode = uiState.themeMode) {
                Crossfade(
                    targetState = uiState.activePreview,
                    label = "pideck_screen_transition",
                ) { previewTarget ->
                    if (previewTarget != null) {
                        InAppWebPreviewScreen(
                            title = previewTarget.title,
                            initialUrl = previewTarget.url,
                            onClose = { launcherViewModel.closeWebPreview() },
                            onOpenExternally = { url ->
                                launcherViewModel.openExternalUrl(previewTarget.title, url)
                            },
                        )
                    } else {
                        LauncherScreen(
                            uiState = uiState,
                            viewModel = launcherViewModel,
                        )
                    }
                }
            }
        }
    }
}
