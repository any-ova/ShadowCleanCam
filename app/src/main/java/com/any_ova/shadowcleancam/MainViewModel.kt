// C:\ShadowCleanCam\app\src\main\java\com\any_ova\shadowcleancam\MainViewModel.kt
package com.any_ova.shadowcleancam

import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.any_ova.shadowcleancam.ml.ShadowAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState = _uiState.asStateFlow()

    private val shadowAnalyzer = ShadowAnalyzer()
    private var lastAnalyzeTime = 0L
    private var lastCorrectedBitmapTime = 0L
    private val correctedBitmapIntervalMs = 1000L
    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.value = _uiState.value.copy(hasCameraPermission = granted)
    }

    fun onCameraReady() {
        _uiState.value = _uiState.value.copy(isCameraReady = true)
    }

    fun onToggleShadowHighlight() {
        _uiState.value = _uiState.value.copy(
            isShadowHighlightEnabled = !_uiState.value.isShadowHighlightEnabled
        )
    }

    fun onToggleShadowRemoval() {
        _uiState.value = _uiState.value.copy(
            isShadowRemovalEnabled = !_uiState.value.isShadowRemovalEnabled
        )
    }

    fun onResetStats() {
        _uiState.value = _uiState.value.copy(
            faceShadowCoveragePercent = null,
            lastFrameShadowScore = null,
            facesInFrame = 0,
            errorMessage = null,
            correctedFaceBitmap = null,
            faceBoundsNorm = null,
            shadowMask = emptyList(),

        )
    }
    fun onPreviewSizeChanged(w: Int, h: Int) {
        _uiState.value = _uiState.value.copy(previewWidth = w, previewHeight = h)
    }
    fun analyzeFrame(imageProxy: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAnalyzeTime < 200) {
            imageProxy.close()
            return
        }
        lastAnalyzeTime = now

        viewModelScope.launch {
            try {
                val result = shadowAnalyzer.analyze(
                    imageProxy,
                    _uiState.value.previewWidth,
                    _uiState.value.previewHeight
                )
                _uiState.value = _uiState.value.copy(
                    faceShadowCoveragePercent = result.faceShadowCoveragePercent,
                    lastFrameShadowScore = result.shadowScore,
                    facesInFrame = result.facesCount,
                    isProcessing = false,
                    correctedFaceBitmap = result.processedBitmap,
                    faceBoundsNorm = result.faceBoundsNorm,
                    shadowMask = result.shadowMask,
                    // НОВОЕ:
                    sourceWidth = result.sourceWidth,
                    sourceHeight = result.sourceHeight
                )
            } catch (e: Exception) {
                Log.e("ShadowCleanCam", "Analyze error", e)
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = e.message
                )
                imageProxy.close()
            }
        }
    }
}