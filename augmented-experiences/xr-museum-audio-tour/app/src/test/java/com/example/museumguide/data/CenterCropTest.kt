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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric provides real android.graphics.Rect and Bitmap implementations.
@RunWith(RobolectricTestRunner::class)
class CenterCropTest {

    @Test
    fun centerCropRect_keepsTheMiddleOfTheGlassesPhoto() {
        // 1920 / 1.4 = 1371 and 1080 / 1.4 = 771; the margins are rounded down to even pixels.
        assertEquals(Rect(274, 154, 1645, 925), centerCropRect(1920, 1080, 1.4f))
    }

    @Test
    fun centerCropRect_atZoomOne_keepsTheWholePhoto() {
        assertEquals(Rect(0, 0, 1920, 1080), centerCropRect(1920, 1080, 1f))
    }

    @Test
    fun cropCenter_returnsTheMiddleWithoutResizing() {
        val photo = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)

        val cropped = cropCenter(photo, 1.4f)

        assertEquals(1371, cropped.width)
        assertEquals(771, cropped.height)
    }

    @Test
    fun cropCenter_withoutZoom_returnsThePhotoItself() {
        val photo = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)

        assertSame(photo, cropCenter(photo, 1f))
    }
}
