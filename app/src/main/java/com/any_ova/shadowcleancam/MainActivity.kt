package com.any_ova.shadowcleancam

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.any_ova.shadowcleancam.ui.MainScreen
import com.any_ova.shadowcleancam.ui.theme.ShadowCleanCamTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onCameraPermissionResult(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ShadowCleanCamTheme {
                val uiState by viewModel.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED

                    if (!hasPermission) {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    } else {
                        viewModel.onCameraPermissionResult(true)
                    }
                }

                MainScreen(
                    viewModel = viewModel,
                    state = uiState,
                    onToggleShadowHighlight = viewModel::onToggleShadowHighlight,
                    onToggleShadowRemoval = viewModel::onToggleShadowRemoval,   // ← ДОБАВИТЬ ЭТУ СТРОКУ
                    onResetStats = viewModel::onResetStats,
                    onCameraReady = viewModel::onCameraReady,
                    onPreviewSizeChanged = viewModel::onPreviewSizeChanged
                )
            }
        }
    }
}