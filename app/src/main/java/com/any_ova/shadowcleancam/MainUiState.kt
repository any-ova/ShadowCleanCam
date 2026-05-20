// C:\ShadowCleanCam\app\src\main\java\com\any_ova\shadowcleancam\MainUiState.kt
package com.any_ova.shadowcleancam

import android.graphics.Bitmap
import android.graphics.RectF
import com.any_ova.shadowcleancam.ml.ShadowBlock

data class MainUiState(
    val hasCameraPermission: Boolean = false,
    val isCameraReady: Boolean = false,
    val isShadowHighlightEnabled: Boolean = true,
    val isShadowRemovalEnabled: Boolean = true,        // ← новый флаг: показывать исправленный кадр
    val faceShadowCoveragePercent: Float? = null,
    val lastFrameShadowScore: Float? = null,
    val facesInFrame: Int = 0,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val correctedFaceBitmap: Bitmap? = null,           // ← исправленный bitmap лица
    val faceBoundsNorm: RectF? = null,                 // ← bounds лица в нормализованных координатах
    val shadowMask: List<ShadowBlock> = emptyList()  ,  // ← маска теней
    val previewWidth: Int = 0,
    val previewHeight: Int = 0,
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0
)