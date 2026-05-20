// C:\ShadowCleanCam\app\src\main\java\com\any_ova\shadowcleancam\components\ShadowOverlay.kt
package com.any_ova.shadowcleancam.components

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import com.any_ova.shadowcleancam.ml.ShadowBlock

@Composable
fun ShadowOverlay(
    modifier: Modifier = Modifier,
    facesInFrame: Int,
    shadowCoveragePercent: Float?,
    faceBoundsNorm: RectF?,
    shadowMask: List<ShadowBlock>,
    correctedBitmap: Bitmap?,
    sourceWidth: Int,
    sourceHeight: Int,
    showHighlight: Boolean,
    showCorrected: Boolean
) {
    Box(modifier = modifier.fillMaxSize()) {

        // Слой 1: патч коррекции строго в пределах рамки лица
        if (showCorrected &&
            correctedBitmap != null &&
            faceBoundsNorm != null &&
            facesInFrame > 0
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val previewW = size.width
                val previewH = size.height

                val faceLeft = faceBoundsNorm.left * previewW
                val faceTop = faceBoundsNorm.top * previewH
                val faceRight = faceBoundsNorm.right * previewW
                val faceBottom = faceBoundsNorm.bottom * previewH
                val faceW = faceRight - faceLeft
                val faceH = faceBottom - faceTop

                if (faceW <= 0f || faceH <= 0f) return@Canvas

                val scaled = Bitmap.createScaledBitmap(
                    correctedBitmap,
                    faceW.toInt().coerceAtLeast(1),
                    faceH.toInt().coerceAtLeast(1),
                    true
                )

                drawImage(
                    image = scaled.asImageBitmap(),
                    topLeft = Offset(faceLeft, faceTop)
                )
            }
        }

        // Слой 2: маска теней внутри рамки
        if (showHighlight &&
            faceBoundsNorm != null &&
            shadowMask.isNotEmpty() &&
            facesInFrame > 0
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val faceLeft = faceBoundsNorm.left * size.width
                val faceTop = faceBoundsNorm.top * size.height
                val faceRight = faceBoundsNorm.right * size.width
                val faceBottom = faceBoundsNorm.bottom * size.height
                val faceW = faceRight - faceLeft
                val faceH = faceBottom - faceTop

                for (block in shadowMask) {
                    val bLeft = faceLeft + block.left * faceW
                    val bTop = faceTop + block.top * faceH
                    val bRight = faceLeft + block.right * faceW
                    val bBottom = faceTop + block.bottom * faceH

                    drawRect(
                        color = Color(
                            1f,
                            0.15f,
                            0.0f,
                            (block.intensity * 0.75f).coerceIn(0f, 0.85f)
                        ),
                        topLeft = Offset(bLeft, bTop),
                        size = Size(bRight - bLeft, bBottom - bTop)
                    )
                }
            }
        }

        // Слой 3: общий индикатор теней по всему кадру, когда нет маски
        if (showHighlight &&
            shadowMask.isEmpty() &&
            facesInFrame > 0 &&
            shadowCoveragePercent != null
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val alpha = when {
                    shadowCoveragePercent < 15f -> 0.08f
                    shadowCoveragePercent < 30f -> 0.12f
                    shadowCoveragePercent < 50f -> 0.18f
                    shadowCoveragePercent < 75f -> 0.22f
                    else -> 0.28f
                }
                val color = when {
                    shadowCoveragePercent < 30f -> Color.Green.copy(alpha = alpha)
                    shadowCoveragePercent < 50f -> Color.Yellow.copy(alpha = alpha)
                    else -> Color.Red.copy(alpha = alpha)
                }
                drawRect(color)
            }
        }

        // DEBUG: рамка вокруг лица
        if (faceBoundsNorm != null && facesInFrame > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val left = faceBoundsNorm.left * size.width
                val top = faceBoundsNorm.top * size.height
                val right = faceBoundsNorm.right * size.width
                val bottom = faceBoundsNorm.bottom * size.height
                drawRect(
                    color = Color.Cyan,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                )
            }
        }
    }
}