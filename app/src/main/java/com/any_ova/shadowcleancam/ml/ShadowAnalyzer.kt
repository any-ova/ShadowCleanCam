// C:\ShadowCleanCam\app\src\main\java\com\any_ova\shadowcleancam\ml\ShadowAnalyzer.kt
package com.any_ova.shadowcleancam.ml
import android.graphics.Matrix
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.math.min

class ShadowAnalyzer {

    private val detector: FaceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .build()
    )

    @OptIn(ExperimentalGetImage::class)
    suspend fun analyze(
        imageProxy: ImageProxy,
        previewWidth: Int,
        previewHeight: Int
    ): ShadowAnalysisResult {
        val mediaImage = imageProxy.image
            ?: return ShadowAnalysisResult(0, null, null).also { imageProxy.close() }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        val faces = detector.process(inputImage).await()

        val sourceBitmap = imageProxy.toBitmap()
        if (sourceBitmap == null || faces.isEmpty()) {
            imageProxy.close()
            return ShadowAnalysisResult(faces.size, null, null)
        }

        val uprightBitmap = if (rotation == 0) {
            sourceBitmap
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(
                sourceBitmap,
                0,
                0,
                sourceBitmap.width,
                sourceBitmap.height,
                matrix,
                true
            )
        }

        val face = faces.maxBy { it.boundingBox.width() * it.boundingBox.height() }
        val box = face.boundingBox

        val left = box.left.coerceAtLeast(0)
        val top = box.top.coerceAtLeast(0)
        val right = box.right.coerceAtMost(uprightBitmap.width)
        val bottom = box.bottom.coerceAtMost(uprightBitmap.height)

        if (right <= left || bottom <= top) {
            imageProxy.close()
            return ShadowAnalysisResult(faces.size, null, null)
        }

        val bmpW = uprightBitmap.width.toFloat()
        val bmpH = uprightBitmap.height.toFloat()

        val scale = maxOf(
            previewWidth.toFloat() / bmpW,
            previewHeight.toFloat() / bmpH
        )

        val offsetX = (previewWidth - bmpW * scale) / 2f
        val offsetY = (previewHeight - bmpH * scale) / 2f

        val normLeft = (left * scale + offsetX) / previewWidth
        val normTop = (top * scale + offsetY) / previewHeight
        val normRight = (right * scale + offsetX) / previewWidth
        val normBottom = (bottom * scale + offsetY) / previewHeight

        val faceBoundsNorm1 = RectF(
            normLeft.coerceIn(0f, 1f),
            normTop.coerceIn(0f, 1f),
            normRight.coerceIn(0f, 1f),
            normBottom.coerceIn(0f, 1f)
        )
        val mirroredFaceBoundsNorm = RectF(
            1f - faceBoundsNorm1.right,
            faceBoundsNorm1.top,
            1f - faceBoundsNorm1.left,
            faceBoundsNorm1.bottom
        )
        val faceBoundsNorm = mirroredFaceBoundsNorm

        val faceRegion = Bitmap.createBitmap(
            uprightBitmap,
            left,
            top,
            right - left,
            bottom - top
        )

        val mirrorMatrix = Matrix().apply {
            preScale(-1f, 1f)
        }

        val mirroredFaceRegion = Bitmap.createBitmap(
            faceRegion,
            0,
            0,
            faceRegion.width,
            faceRegion.height,
            mirrorMatrix,
            true
        )

        val shadowCoverage = calculateShadowCoverage(mirroredFaceRegion)
        val shadowScore = shadowCoverage / 100f
        val shadowMask = ShadowRemover.buildShadowMask(mirroredFaceRegion)

        val correctedBitmap = if (shadowCoverage > 15f) {
            ShadowRemover.removeShadows(mirroredFaceRegion)
        } else {
            mirroredFaceRegion
        }

        imageProxy.close()
        return ShadowAnalysisResult(
            facesCount = faces.size,
            faceShadowCoveragePercent = shadowCoverage,
            shadowScore = shadowScore,
            processedBitmap = correctedBitmap,
            faceBoundsNorm = faceBoundsNorm,
            shadowMask = shadowMask,
            sourceWidth = uprightBitmap.width,
            sourceHeight = uprightBitmap.height
        )
    }
    private fun calculateShadowCoverage(bitmap: Bitmap): Float {
        val w = bitmap.width
        val h = bitmap.height
        val gridX = 6
        val gridY = 6
        val blockW = max(1, w / gridX)
        val blockH = max(1, h / gridY)

        // Яркость каждого блока
        val brightnesses = FloatArray(gridX * gridY)
        for (row in 0 until gridY) {
            for (col in 0 until gridX) {
                val x0 = col * blockW
                val y0 = row * blockH
                brightnesses[row * gridX + col] = avgBrightness(
                    bitmap, x0, y0,
                    min(x0 + blockW, w),
                    min(y0 + blockH, h)
                )
            }
        }

        // Самый светлый блок = эталон освещённого участка лица
        val maxBrightness = brightnesses.max() ?: return 0f
        if (maxBrightness < 20f) return 0f  // Вся сцена слишком тёмная — не считаем

        // Тень = блок темнее 75% от самого светлого
        val threshold = maxBrightness * 0.75f
        val shadowCount = brightnesses.count { it < threshold }

        return (shadowCount.toFloat() / brightnesses.size * 100f).coerceIn(0f, 100f)
    }
    private fun avgBrightness(bitmap: Bitmap, x0: Int, y0: Int, x1: Int, y1: Int): Float {
        val width = x1 - x0
        val height = y1 - y0
        if (width <= 0 || height <= 0) return 0f

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, x0, y0, width, height)

        var sum = 0L
        var count = 0L

        for (p in pixels) {
            val r = Color.red(p)
            val g = Color.green(p)
            val b = Color.blue(p)
            val brightness = 0.299f * r + 0.587f * g + 0.114f * b
            sum += brightness.toLong()
            count++
        }

        return if (count == 0L) 0f else sum.toFloat() / count.toFloat()
    }
}