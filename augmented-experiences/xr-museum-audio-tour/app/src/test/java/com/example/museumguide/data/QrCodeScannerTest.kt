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
import java.util.concurrent.Executor
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric provides a real android.graphics.Bitmap and Rect.
@RunWith(RobolectricTestRunner::class)
class QrCodeScannerTest {
    val photo = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)

    /** Delivers [results] for every photo, as a decoder would. */
    class ResultsScanner(val results: List<DecodedQrCode>?) : QrCodeScanner {
        override fun scanQrCodes(
            uprightBitmap: Bitmap,
            callbackExecutor: Executor,
            onResult: (List<DecodedQrCode>?) -> Unit,
        ) = callbackExecutor.execute { onResult(results) }
    }

    @Test
    fun scanPrimaryQrCode_returnsTheCodeNearestTheMiddle() = runTest {
        val edge = DecodedQrCode("EDGE", Rect(0, 0, 20, 20))
        val middle = DecodedQrCode("MIDDLE", Rect(40, 40, 60, 60))
        val scanner = ResultsScanner(listOf(edge, middle))

        assertEquals("MIDDLE", scanner.scanPrimaryQrCode(photo))
    }

    @Test
    fun scanPrimaryQrCode_withNoCodeOrAFailedDecode_returnsNull() = runTest {
        assertNull(ResultsScanner(emptyList()).scanPrimaryQrCode(photo))
        assertNull(ResultsScanner(null).scanPrimaryQrCode(photo))
    }

    @Test
    fun scanPrimaryQrCodeWithZoom_findsACodeOnlyInACropOfTheMiddle() = runTest {
        val sizes = mutableListOf<Int>()
        // Finds the code only once the photo is cropped to 60 pixels wide or less.
        val scanner = object : QrCodeScanner {
            override fun scanQrCodes(
                uprightBitmap: Bitmap,
                callbackExecutor: Executor,
                onResult: (List<DecodedQrCode>?) -> Unit,
            ) {
                sizes += uprightBitmap.width
                val isSmallEnough = uprightBitmap.width <= 60
                val codes = if (isSmallEnough) listOf(DecodedQrCode("SMALL")) else emptyList()
                callbackExecutor.execute { onResult(codes) }
            }
        }

        assertEquals("SMALL", scanner.scanPrimaryQrCodeWithZoom(photo))
        // The full photo, then 1.4x (71 px) and 1.6x (62 px) crops, then 1.8x (55 px) finds it.
        assertEquals(listOf(100, 71, 62, 55), sizes)
    }

    @Test
    fun scanPrimaryQrCodeWithZoom_withNoCode_triesEveryZoomAndReturnsNull() = runTest {
        assertNull(ResultsScanner(emptyList()).scanPrimaryQrCodeWithZoom(photo))
    }

    @Test
    fun normalizeValue_rejectsBlankValues() {
        assertNull(QrCodeScanner.normalizeValue(null))
        assertNull(QrCodeScanner.normalizeValue("  "))
        assertEquals(" MONA-LISA ", QrCodeScanner.normalizeValue(" MONA-LISA "))
    }
}
