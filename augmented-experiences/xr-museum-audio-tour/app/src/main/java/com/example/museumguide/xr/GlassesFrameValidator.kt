/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide.xr

import android.graphics.Bitmap
import androidx.core.graphics.get
import kotlin.math.sqrt

/**
 * Recognizes broken frames from the glasses' camera, which it sends while warming up or when a
 * frame isn't fully written. Each check samples a grid of pixels, so it's cheap enough for every
 * frame.
 */
object GlassesFrameValidator {

    /** Minimum luminance population standard deviation for an exposed camera frame. */
    const val MIN_VALID_FRAME_LUMA_STD_DEV = 2.0

    /**
     * Returns `true` when [bitmap] passes all camera frame-integrity checks:
     * - Not an all-black warmup frame ([isLikelyBlackWarmupFrame]),
     * - Not a solid neutral-gray encoder warmup keyframe with `stdDev < 2.0`
     *   ([isLikelyUniformGrayWarmupFrame]), and
     * - Does not contain unwritten zero-filled `YUV_420_888` (`Y=0, U=0, V=0`) green bands
     *   ([hasCorruptedGreenRegion]).
     */
    fun isUsableFrame(bitmap: Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return false
        return !isLikelyBlackWarmupFrame(bitmap) &&
            !isLikelyUniformGrayWarmupFrame(bitmap) &&
            !hasCorruptedGreenRegion(bitmap)
    }

    /**
     * Returns `true` when [bitmap] appears to be an unexposed all-black camera warmup frame
     * delivered immediately after opening the sensor stream.
     */
    fun isLikelyBlackWarmupFrame(bitmap: Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return true
        val gridSteps = 5
        for (gy in 1..gridSteps) {
            val y = (bitmap.height * gy / (gridSteps + 1)).coerceIn(0, bitmap.height - 1)
            for (gx in 1..gridSteps) {
                val x = (bitmap.width * gx / (gridSteps + 1)).coerceIn(0, bitmap.width - 1)
                val pixel = bitmap[x, y]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                if (r > 8 || g > 8 || b > 8) {
                    return false
                }
            }
        }
        return true
    }

    /**
     * Computes the population standard deviation of pixel luminance (`Y = 0.299R + 0.587G +
     * 0.114B`) sampled across a uniform grid on [bitmap].
     */
    fun computeLuminanceStdDev(bitmap: Bitmap): Double {
        if (bitmap.width <= 0 || bitmap.height <= 0) return 0.0
        val gridSteps = 8
        val samples = DoubleArray(gridSteps * gridSteps)
        var count = 0
        var sum = 0.0
        for (gy in 1..gridSteps) {
            val y = (bitmap.height * gy / (gridSteps + 1)).coerceIn(0, bitmap.height - 1)
            for (gx in 1..gridSteps) {
                val x = (bitmap.width * gx / (gridSteps + 1)).coerceIn(0, bitmap.width - 1)
                val pixel = bitmap[x, y]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val luma = 0.299 * r + 0.587 * g + 0.114 * b
                samples[count++] = luma
                sum += luma
            }
        }
        if (count == 0) return 0.0
        val mean = sum / count
        var varianceSum = 0.0
        for (i in 0 until count) {
            val diff = samples[i] - mean
            varianceSum += diff * diff
        }
        return sqrt(varianceSum / count)
    }

    /**
     * Returns `true` when [bitmap] is a featureless solid neutral-gray warmup frame
     * (`Y ≈ const, U ≈ 128, V ≈ 128`, luminance `stdDev < 2.0`) emitted by `VirtualCamera`
     * before the sensor/ISP stream has latched onto an exposed frame.
     */
    fun isLikelyUniformGrayWarmupFrame(bitmap: Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return true
        val gridSteps = 5
        for (gy in 1..gridSteps) {
            val y = (bitmap.height * gy / (gridSteps + 1)).coerceIn(0, bitmap.height - 1)
            for (gx in 1..gridSteps) {
                val x = (bitmap.width * gx / (gridSteps + 1)).coerceIn(0, bitmap.width - 1)
                val pixel = bitmap[x, y]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val maxCh = maxOf(r, g, b)
                val minCh = minOf(r, g, b)
                if (maxCh - minCh > 6) {
                    return false
                }
                val luma = (r + g + b) / 3
                if (luma < 64 || luma > 160) {
                    return false
                }
            }
        }
        return computeLuminanceStdDev(bitmap) < MIN_VALID_FRAME_LUMA_STD_DEV
    }

    /**
     * Returns `true` when [pixel] matches the bright green `RGB(0, 135, 0)` produced by
     * converting an unwritten/zero-initialized `YUV_420_888` pixel (`Y=0, U=0, V=0`) to RGB.
     */
    fun isYuvZeroGreenPixel(pixel: Int): Boolean {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return r <= 6 && g in 126..144 && b <= 6
    }

    /**
     * Returns `true` when [bitmap] contains a missing/unwritten `YUV_420_888` (`Y=0, U=0, V=0`)
     * solid-green region (`RGB(0, 135, 0)`) caused by a partially flushed or truncated
     * `VirtualCamera` frame buffer.
     */
    fun hasCorruptedGreenRegion(bitmap: Bitmap): Boolean {
        if (bitmap.width <= 0 || bitmap.height <= 0) return false
        val gridSize = 16
        val colGreenCounts = IntArray(gridSize)
        var totalGreenCount = 0
        for (gy in 0 until gridSize) {
            val y = ((bitmap.height - 1) * gy / (gridSize - 1)).coerceIn(0, bitmap.height - 1)
            var rowGreenCount = 0
            for (gx in 0 until gridSize) {
                val x = ((bitmap.width - 1) * gx / (gridSize - 1)).coerceIn(0, bitmap.width - 1)
                if (isYuvZeroGreenPixel(bitmap[x, y])) {
                    rowGreenCount++
                    colGreenCounts[gx]++
                    totalGreenCount++
                }
            }
            if (rowGreenCount >= 12) {
                return true
            }
        }
        if (colGreenCounts.any { it >= 12 }) {
            return true
        }
        return totalGreenCount >= 16
    }
}
