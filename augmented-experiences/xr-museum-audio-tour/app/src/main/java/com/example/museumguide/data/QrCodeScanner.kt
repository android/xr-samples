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
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.math.hypot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

// How much a code's distance from the center lowers its score in selectPrimaryQrCode, and the
// lowest that factor goes, so a large code near the edge can still beat a tiny one in the middle.
const val QR_CODE_CENTER_WEIGHT = 0.6f
const val QR_CODE_MIN_CENTRALITY = 0.25f

/**
 * Zooms tried in turn when scanning a photo for a QR code, starting with the full photo. ML Kit
 * finds small QR codes in a crop of the middle of a glasses photo that it misses in the full photo.
 * The crops are cut on the phone because changing the glasses camera's zoom while it streams
 * corrupts frames.
 */
val QR_CODE_ZOOMS = listOf(1f, 1.4f, 1.6f, 1.8f, 2.0f, 2.2f, 2.4f, 2.6f)

/** A QR code decoded from a photo, and where it is in the photo. */
data class DecodedQrCode(val rawValue: String, val boundingBox: Rect? = null)

/**
 * Reads QR codes, such as the ones printed on the artwork posters, in upright photos from the
 * glasses' or the phone's camera.
 *
 * This interface is defined by the app, so any decoder can be plugged in. [MlKitQrCodeScanner] is
 * the default.
 */
interface QrCodeScanner : AutoCloseable {

    /**
     * Scans [uprightBitmap] for QR codes and delivers them (or `null` if decoding failed) on
     * [callbackExecutor].
     */
    fun scanQrCodes(
        uprightBitmap: Bitmap,
        callbackExecutor: Executor,
        onResult: (List<DecodedQrCode>?) -> Unit,
    )

    override fun close() {}

    companion object {
        /** Returns [rawValue] if it isn't empty or blank, or `null` otherwise. */
        fun normalizeValue(rawValue: String?): String? =
            rawValue?.takeIf { it.isNotEmpty() && it.any { ch -> !ch.isWhitespace() } }

        /**
         * Returns the primary non-empty code in [candidates]. With a positive [imageWidth] and
         * [imageHeight] and bounding boxes, prefers the largest code nearest the center of the
         * visitor's view.
         */
        fun selectPrimaryQrCode(
            candidates: List<DecodedQrCode>,
            imageWidth: Int = 0,
            imageHeight: Int = 0,
        ): DecodedQrCode? {
            val valid = candidates.mapNotNull { candidate ->
                val normalized = normalizeValue(candidate.rawValue) ?: return@mapNotNull null
                candidate.copy(rawValue = normalized)
            }
            if (valid.size <= 1 || imageWidth <= 0 || imageHeight <= 0) {
                return valid.firstOrNull()
            }
            val centerX = imageWidth / 2f
            val centerY = imageHeight / 2f
            val maxCenterDist = hypot(centerX, centerY).coerceAtLeast(1f)
            return valid.maxByOrNull { candidate ->
                val box = candidate.boundingBox ?: return@maxByOrNull 0f
                val clampedWidth =
                    (box.right.coerceIn(0, imageWidth) - box.left.coerceIn(0, imageWidth))
                        .coerceAtLeast(1)
                val clampedHeight =
                    (box.bottom.coerceIn(0, imageHeight) - box.top.coerceIn(0, imageHeight))
                        .coerceAtLeast(1)
                val area = clampedWidth.toFloat() * clampedHeight
                val dist = hypot(box.exactCenterX() - centerX, box.exactCenterY() - centerY)
                val centrality =
                    (1f - QR_CODE_CENTER_WEIGHT * (dist / maxCenterDist))
                        .coerceIn(QR_CODE_MIN_CENTRALITY, 1f)
                area * centrality
            }
        }
    }
}

/**
 * Returns the text of the primary QR code in [photo] (see [QrCodeScanner.selectPrimaryQrCode]), or
 * `null` if there isn't one or decoding failed.
 */
suspend fun QrCodeScanner.scanPrimaryQrCode(photo: Bitmap): String? =
    suspendCancellableCoroutine { continuation ->
        // Runs the callback on whichever thread delivers it; resuming is thread safe.
        scanQrCodes(photo, callbackExecutor = Runnable::run) { results ->
            val primary =
                QrCodeScanner.selectPrimaryQrCode(results.orEmpty(), photo.width, photo.height)
            if (continuation.isActive) continuation.resume(primary?.rawValue)
        }
    }

/**
 * Returns the text of the primary QR code in [photo] or in a crop of its middle (see
 * [QR_CODE_ZOOMS]), or `null` if none of them has one. Each crop copies pixels, so they're cut on
 * [dispatcher], off the main thread, and freed right after scanning.
 */
suspend fun QrCodeScanner.scanPrimaryQrCodeWithZoom(
    photo: Bitmap,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): String? = withContext(dispatcher) {
    for (zoom in QR_CODE_ZOOMS) {
        val crop = cropCenter(photo, zoom)
        try {
            scanPrimaryQrCode(crop)?.let { return@withContext it }
        } finally {
            // scanPrimaryQrCode waits for ML Kit to finish with the crop, so it can be freed.
            if (crop !== photo) crop.recycle()
        }
    }
    null
}

/** Default [QrCodeScanner] backed by on-device ML Kit Barcode Scanning, so it works offline. */
class MlKitQrCodeScanner : QrCodeScanner {

    private val scannerDelegate = lazy<BarcodeScanner> {
        // Only looks for QR codes, which is faster than looking for every barcode format.
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
        )
    }
    private val scanner by scannerDelegate

    override fun scanQrCodes(
        uprightBitmap: Bitmap,
        callbackExecutor: Executor,
        onResult: (List<DecodedQrCode>?) -> Unit,
    ) {
        val task =
            try {
                scanner.process(InputImage.fromBitmap(uprightBitmap, 0))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start ML Kit QR code scanning", e)
                callbackExecutor.execute { onResult(null) }
                return
            }

        task
            .addOnSuccessListener(callbackExecutor) { barcodes ->
                val decoded = barcodes.mapNotNull { barcode ->
                    val raw = QrCodeScanner.normalizeValue(barcode.rawValue)
                        ?: return@mapNotNull null
                    DecodedQrCode(rawValue = raw, boundingBox = barcode.boundingBox)
                }
                onResult(decoded)
            }
            .addOnFailureListener(callbackExecutor) { error ->
                Log.e(TAG, "ML Kit QR code scanning failed", error)
                onResult(null)
            }
    }

    override fun close() {
        if (scannerDelegate.isInitialized()) scanner.close()
    }

    companion object {
        const val TAG = "MlKitQrCodeScanner"
    }
}
