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

/** Test double that returns [croppedPhoto] when set, or the photo unchanged, and records inputs. */
class FakeArtworkCropper : ArtworkCropper {
    var croppedPhoto: Bitmap? = null
    val photosToCrop = mutableListOf<Bitmap>()
    var isClosed = false
        private set

    override suspend fun cropPhoto(photo: Bitmap): Bitmap {
        photosToCrop += photo
        return croppedPhoto ?: photo
    }

    override fun close() {
        isClosed = true
    }
}
