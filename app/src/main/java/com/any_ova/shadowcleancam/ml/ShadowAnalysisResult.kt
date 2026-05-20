// C:\ShadowCleanCam\app\src\main\java\com\any_ova\shadowcleancam\ml\ShadowAnalysisResult.kt
package com.any_ova.shadowcleancam.ml

import android.graphics.Bitmap
import android.graphics.RectF

data class ShadowAnalysisResult(
    val facesCount: Int,
    val faceShadowCoveragePercent: Float?,
    val shadowScore: Float?,
    val processedBitmap: Bitmap? = null,
    val faceBoundsNorm: RectF? = null, // 0..1
    val shadowMask: List<ShadowBlock> = emptyList(),
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0
)