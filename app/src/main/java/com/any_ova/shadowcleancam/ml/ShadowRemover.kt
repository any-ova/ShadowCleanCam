package com.any_ova.shadowcleancam.ml

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object ShadowRemover {

    fun removeShadows(bitmap: Bitmap): Bitmap {
        val src = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src

        val gridX = 24
        val gridY = 24

        val brightnessGrid = FloatArray(gridX * gridY)
        for (gy in 0 until gridY) {
            for (gx in 0 until gridX) {
                val x0 = gx * w / gridX
                val y0 = gy * h / gridY
                val x1 = (gx + 1) * w / gridX
                val y1 = (gy + 1) * h / gridY
                brightnessGrid[gy * gridX + gx] = avgBrightnessRegion(src, x0, y0, x1, y1)
            }
        }

        val maxBrightness = brightnessGrid.maxOrNull() ?: return src
        if (maxBrightness < 20f) return src

        val threshold = maxBrightness * 0.70f
        val corrected = IntArray(w * h)

        for (y in 0 until h) {
            val fy = y.toFloat() / h * (gridY - 1)
            val y0 = fy.toInt().coerceIn(0, gridY - 1)
            val y1 = min(y0 + 1, gridY - 1)
            val ty = fy - y0

            for (x in 0 until w) {
                val fx = x.toFloat() / w * (gridX - 1)
                val x0 = fx.toInt().coerceIn(0, gridX - 1)
                val x1 = min(x0 + 1, gridX - 1)
                val tx = fx - x0

                val b00 = brightnessGrid[y0 * gridX + x0]
                val b10 = brightnessGrid[y0 * gridX + x1]
                val b01 = brightnessGrid[y1 * gridX + x0]
                val b11 = brightnessGrid[y1 * gridX + x1]

                val localBrightness = bilerp(b00, b10, b01, b11, tx, ty)

                val shadowStrength = ((threshold - localBrightness) / threshold)
                    .coerceIn(0f, 1f)

                if (shadowStrength <= 0.08f) {
                    corrected[y * w + x] = src.getPixel(x, y)
                    continue
                }

                val p = src.getPixel(x, y)
                val a = Color.alpha(p)

                val luma = 0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)

                val lift = 0.28f + 0.32f * shadowStrength
                val targetLuma = (luma + (threshold - luma) * lift).coerceIn(0f, 255f)

                val ratio = if (luma > 0.1f) targetLuma / luma else 1f

                val mix = (0.22f + 0.38f * shadowStrength).coerceIn(0f, 0.55f)

                val r = blendChannel(Color.red(p), ratio, mix)
                val g = blendChannel(Color.green(p), ratio, mix)
                val b = blendChannel(Color.blue(p), ratio, mix)

                corrected[y * w + x] = Color.argb(a, r, g, b)
            }
        }

        src.setPixels(corrected, 0, w, 0, 0, w, h)
        return src
    }
    fun buildShadowMask(bitmap: Bitmap): List<ShadowBlock> {
        val w = bitmap.width
        val h = bitmap.height
        val gridX = 12
        val gridY = 12

        val brightnesses = FloatArray(gridX * gridY)
        for (gy in 0 until gridY) {
            for (gx in 0 until gridX) {
                val x0 = gx * w / gridX
                val y0 = gy * h / gridY
                val x1 = (gx + 1) * w / gridX
                val y1 = (gy + 1) * h / gridY
                brightnesses[gy * gridX + gx] = avgBrightnessRegion(bitmap, x0, y0, x1, y1)
            }
        }

        val maxBrightness = brightnesses.maxOrNull() ?: return emptyList()
        if (maxBrightness < 20f) return emptyList()

        val threshold = maxBrightness * 0.78f
        val result = mutableListOf<ShadowBlock>()

        for (gy in 0 until gridY) {
            for (gx in 0 until gridX) {
                val avg = brightnesses[gy * gridX + gx]
                if (avg < threshold) {
                    val intensity = ((threshold - avg) / threshold).coerceIn(0f, 1f)
                    result.add(
                        ShadowBlock(
                            left = gx.toFloat() / gridX,
                            top = gy.toFloat() / gridY,
                            right = (gx + 1f) / gridX,
                            bottom = (gy + 1f) / gridY,
                            intensity = intensity
                        )
                    )
                }
            }
        }

        return result
    }

    fun mirrorHorizontal(bitmap: Bitmap): Bitmap {
        val matrix = android.graphics.Matrix().apply { preScale(-1f, 1f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun avgBrightnessRegion(bitmap: Bitmap, x0: Int, y0: Int, x1: Int, y1: Int): Float {
        var sum = 0.0
        var count = 0
        val stepX = max(1, (x1 - x0) / 12)
        val stepY = max(1, (y1 - y0) / 12)

        for (y in y0 until y1 step stepY) {
            for (x in x0 until x1 step stepX) {
                val c = bitmap.getPixel(x, y)
                sum += 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
                count++
            }
        }

        return if (count == 0) 0f else (sum / count).toFloat()
    }

    private fun bilerp(v00: Float, v10: Float, v01: Float, v11: Float, tx: Float, ty: Float): Float {
        val a = v00 + (v10 - v00) * tx
        val b = v01 + (v11 - v01) * tx
        return a + (b - a) * ty
    }

    private fun blendChannel(channel: Int, ratio: Float, mix: Float): Int {
        val corrected = (channel * ratio).coerceIn(0f, 255f)
        val value = channel + (corrected - channel) * mix
        return value.toInt().coerceIn(0, 255)
    }
}

data class ShadowBlock(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val intensity: Float
)