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
package com.example.museumguide.data

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.ObjectDetector
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.hypot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Crops a photo to the artwork in it, so Gemini Nano sees the artwork only.
 *
 * This is a custom interface, not part of ML Kit. [MlKitArtworkCropper] implements it with ML Kit.
 */
interface ArtworkCropper : AutoCloseable {
    /** Returns [photo] cropped to the artwork, or [photo] itself if no artwork stands out. */
    suspend fun cropPhoto(photo: Bitmap): Bitmap
}

/**
 * [ArtworkCropper] that uses on-device ML Kit Object Detection to find the object the visitor is
 * looking at, such as a printed artwork on a wall, and crops to it with a little padding.
 */
class MlKitArtworkCropper : ArtworkCropper {
    private val lazyDetector = lazy {
        ObjectDetection.getClient(
            ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
                // Reports every object, not just the most prominent one, so the artwork can be
                // told apart from what's around it.
                .enableMultipleObjects()
                .build(),
        )
    }
    private val detector: ObjectDetector by lazyDetector

    override suspend fun cropPhoto(photo: Bitmap): Bitmap = try {
        // 1. Find the objects in the photo, as rectangles in photo pixels.
        val boxes = detectObjects(photo)

        // 2. Choose which rectangle to crop to, or null to keep the whole photo.
        //    chooseCropBounds (below) picks the box closest to the middle of the photo that is
        //    at least 2% of the photo, then adds padding around it.
        val crop = chooseCropBounds(boxes, photo.width, photo.height)
        Log.d(TAG, "Detected $boxes in ${photo.width}x${photo.height}; crop=$crop")

        // 3. Cut that rectangle out of the photo as a new image.
        if (crop == null) {
            photo
        } else {
            Bitmap.createBitmap(photo, crop.left, crop.top, crop.width(), crop.height())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to crop photo bitmap; using the full photo", e)
        photo
    }

    /**
     * Returns the bounding boxes of the objects ML Kit finds in [photo]. Suspends until ML Kit's
     * success or failure callback runs, so callers get the boxes like a normal return value, or an
     * exception if detection failed.
     */
    suspend fun detectObjects(photo: Bitmap): List<Rect> =
        suspendCancellableCoroutine { continuation ->
            detector
                // The photo is already upright, so no rotation.
                .process(InputImage.fromBitmap(photo, 0))
                .addOnSuccessListener { objects ->
                    if (continuation.isActive) {
                        continuation.resume(objects.map { it.boundingBox })
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resumeWithException(it)
                    }
                }
                .addOnCanceledListener { continuation.cancel() }
        }

    override fun close() {
        if (lazyDetector.isInitialized()) detector.close()
    }

    companion object {
        const val TAG = "ArtworkCropper"

        /**
         * Smallest object worth cropping to, as a fraction of the photo's area. A poster a step
         * away covers only 2 to 4% of a glasses photo.
         */
        const val MIN_AREA_FRACTION = 0.02f

        /** Largest useful crop, as a fraction of the photo's area; bigger crops aren't worth it. */
        const val MAX_AREA_FRACTION = 0.9f

        /** Margin kept around the object on each side, as a fraction of its width or height. */
        const val PADDING_FRACTION = 0.05f

        /**
         * Returns the box closest to the center of a [width] by [height] photo, padded, or null to
         * keep the full photo. The visitor looks toward the artwork, so it's usually the object
         * nearest the center, even when nearby objects are bigger. Boxes smaller than
         * [MIN_AREA_FRACTION] of the photo are ignored, and crops larger than [MAX_AREA_FRACTION]
         * of it are skipped.
         */
        fun chooseCropBounds(boxes: List<Rect>, width: Int, height: Int): Rect? {
            // Float, so multiplying by the fractions below doesn't round to whole pixels.
            val photoArea = width.toFloat() * height

            // Compares the boxes' centers, rather than any overlap, so a large object at the edge
            // doesn't win just because its border reaches into the middle.
            val nearest =
                boxes
                    .filter { it.width() * it.height() >= photoArea * MIN_AREA_FRACTION }
                    .minByOrNull {
                        hypot(it.exactCenterX() - width / 2f, it.exactCenterY() - height / 2f)
                    }
                    ?: return null

            // Padding in pixels: 5% of the box's width on the left and right, and 5% of its height
            // on the top and bottom, so the artwork's edges aren't cut off if the box is tight.
            val padX = (nearest.width() * PADDING_FRACTION).toInt()
            val padY = (nearest.height() * PADDING_FRACTION).toInt()

            // Grow the box by the padding, without going past the photo's edges: each side is
            // clamped to 0 or to the photo's width or height.
            val crop =
                Rect(
                    (nearest.left - padX).coerceAtLeast(0),
                    (nearest.top - padY).coerceAtLeast(0),
                    (nearest.right + padX).coerceAtMost(width),
                    (nearest.bottom + padY).coerceAtMost(height),
                )

            // Cropping to almost the whole photo would barely change it, so it's skipped. An empty
            // rectangle can't be cropped to either.
            val isWorthCropping =
                !crop.isEmpty && crop.width() * crop.height() <= photoArea * MAX_AREA_FRACTION
            return crop.takeIf { isWorthCropping }
        }
    }
}
