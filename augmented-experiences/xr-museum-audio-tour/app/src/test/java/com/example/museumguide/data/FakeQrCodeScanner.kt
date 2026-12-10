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
import java.util.concurrent.Executor

/**
 * Test double that finds the code in [qrCodesByPhoto] for a photo, or else [qrCode], and records
 * the photos it scanned.
 */
class FakeQrCodeScanner : QrCodeScanner {
    var qrCode: String? = null
    val qrCodesByPhoto = mutableMapOf<Bitmap, String>()
    val scannedPhotos = mutableListOf<Bitmap>()

    override fun scanQrCodes(
        uprightBitmap: Bitmap,
        callbackExecutor: Executor,
        onResult: (List<DecodedQrCode>?) -> Unit,
    ) {
        scannedPhotos += uprightBitmap
        val code = qrCodesByPhoto[uprightBitmap] ?: qrCode
        callbackExecutor.execute { onResult(listOfNotNull(code?.let(::DecodedQrCode))) }
    }
}
