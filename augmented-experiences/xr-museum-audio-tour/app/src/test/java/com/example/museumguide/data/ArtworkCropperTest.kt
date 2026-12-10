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

import android.graphics.Rect
import com.example.museumguide.data.MlKitArtworkCropper.Companion.chooseCropBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric provides a real android.graphics.Rect implementation.
@RunWith(RobolectricTestRunner::class)
class ArtworkCropperTest {

    @Test
    fun chooseCropBounds_picksCenteredObjectWithPadding() {
        val small = Rect(0, 0, 300, 300)
        val poster = Rect(500, 200, 1100, 1000) // 600 x 800

        val crop = chooseCropBounds(listOf(small, poster), width = 1920, height = 1080)

        // 5% of 600 = 30px and 5% of 800 = 40px of padding, clamped to the photo's bottom edge.
        assertEquals(Rect(470, 160, 1130, 1040), crop)
    }

    @Test
    fun chooseCropBounds_clampsPaddingToPhotoEdges() {
        val crop = chooseCropBounds(listOf(Rect(0, 0, 1000, 600)), width = 1920, height = 1080)

        assertEquals(Rect(0, 0, 1050, 630), crop)
    }

    @Test
    fun chooseCropBounds_prefersCenteredObjectOverLargerOneOffToTheSide() {
        val largerObject = Rect(0, 850, 1200, 1080) // Larger, but farther from the center.
        val artwork = Rect(800, 300, 1100, 700) // Near the center.

        val crop = chooseCropBounds(listOf(largerObject, artwork), width = 1920, height = 1080)

        assertEquals(Rect(785, 280, 1115, 720), crop)
    }

    @Test
    fun chooseCropBounds_noObjects_keepsFullPhoto() {
        assertNull(chooseCropBounds(emptyList(), width = 1920, height = 1080))
    }

    @Test
    fun chooseCropBounds_onlyTinyObjects_keepsFullPhoto() {
        // 100 x 100 is well under 2% of a 1920 x 1080 photo.
        assertNull(chooseCropBounds(listOf(Rect(0, 0, 100, 100)), width = 1920, height = 1080))
    }
}
