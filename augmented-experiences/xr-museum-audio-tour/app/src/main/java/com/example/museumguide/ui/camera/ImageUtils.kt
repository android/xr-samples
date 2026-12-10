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
package com.example.museumguide.ui.camera

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import androidx.camera.core.ImageProxy
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Longest edge of phone photos sent to Gemini Nano; larger images only add latency without
 * improving answers. Glasses frames are sent at full resolution instead (see GlassesCameraStream).
 */
const val MAX_IMAGE_DIMENSION = 1024

/** Converts a CameraX frame into an upright, downscaled software [Bitmap]. */
fun ImageProxy.toUprightBitmap(maxDimension: Int = MAX_IMAGE_DIMENSION): Bitmap {
    val source = toBitmap()
    val scale = minOf(1f, maxDimension.toFloat() / max(source.width, source.height))
    val matrix =
        Matrix().apply {
            postRotate(imageInfo.rotationDegrees.toFloat())
            postScale(scale, scale)
        }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

/** Decodes a Photo Picker [uri] off the main thread into a downscaled software [Bitmap]. */
suspend fun ContentResolver.decodeScaledBitmap(
    uri: Uri,
    maxDimension: Int = MAX_IMAGE_DIMENSION,
): Bitmap? = withContext(Dispatchers.IO) {
    // ImageDecoder applies EXIF orientation; software allocation lets ML Kit read the pixels.
    ImageDecoder.decodeBitmap(
        ImageDecoder.createSource(this@decodeScaledBitmap, uri),
    ) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val scale =
            minOf(1f, maxDimension.toFloat() / max(info.size.width, info.size.height))
        decoder.setTargetSize(
            (info.size.width * scale).toInt().coerceAtLeast(1),
            (info.size.height * scale).toInt().coerceAtLeast(1),
        )
    }
}
