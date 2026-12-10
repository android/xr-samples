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
package com.example.museumguide.ui.print

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// A US Letter page in points.
const val PAGE_WIDTH = 612f
const val PAGE_HEIGHT = 792f

// Robolectric provides a real android.graphics.RectF.
@RunWith(RobolectricTestRunner::class)
class PrintArtworkTest {
    @Test
    fun posterImageRect_wideImage_fillsWidthAndCentersOnThePage() {
        val image = posterImageRect(2000, 1000, PAGE_WIDTH, PAGE_HEIGHT)

        // 612 - 2 * 36 (margins) - 2 * 19 (frame) = 502 points wide, at the 2:1 aspect ratio.
        assertEquals(502f, image.width(), 0.01f)
        assertEquals(251f, image.height(), 0.01f)
        assertEquals((PAGE_WIDTH - image.width()) / 2, image.left, 0.01f)
    }

    @Test
    fun posterImageRect_tallImage_fillsHeightLeavingRoomForTheQrCode() {
        val image = posterImageRect(1000, 2000, PAGE_WIDTH, PAGE_HEIGHT)

        // 792 - 2 * 36 (margins) - 2 * 19 (frame) - (22 + 108) (QR code) = 552 points tall.
        assertEquals(552f, image.height(), 0.01f)
        assertEquals(276f, image.width(), 0.01f)
        assertEquals(MARGIN + FRAME_WIDTH + FRAME_GAP, image.top, 0.01f)
    }

    @Test
    fun posterImageRect_wideArtworkIsBiggerTurnedSideways_tallArtworkUpright() {
        val wideUpright = posterImageRect(2000, 1000, PAGE_WIDTH, PAGE_HEIGHT)
        val wideSideways = posterImageRect(2000, 1000, PAGE_HEIGHT, PAGE_WIDTH)
        val tallUpright = posterImageRect(1000, 2000, PAGE_WIDTH, PAGE_HEIGHT)
        val tallSideways = posterImageRect(1000, 2000, PAGE_HEIGHT, PAGE_WIDTH)

        assertTrue(wideSideways.width() > wideUpright.width())
        assertTrue(tallUpright.width() > tallSideways.width())
    }

    @Test
    fun qrCodeModules_isSquareWithAFinderPatternInTheCorner() {
        val modules = qrCodeModules("MONA-LISA")

        assertEquals(modules.width, modules.height)
        // Short uppercase text fits the smallest QR code, 21 squares across.
        assertEquals(21, modules.width)
        // With no border, the top-left finder pattern starts at the very first square.
        assertTrue(modules[0, 0])
    }
}
