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
package com.example.museumguide

import com.example.museumguide.data.MuseumCatalogDataSource
import com.example.museumguide.ui.print.MARGIN
import com.example.museumguide.ui.print.QR_CODE_GAP
import com.example.museumguide.ui.print.QR_CODE_SIZE
import com.example.museumguide.ui.print.qrCodeLeft
import com.example.museumguide.ui.print.qrCodeModules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkCatalogAndPrintTest {
    @Test
    fun qrCodeGap_preservesFourModuleQuietZoneForAllArtworks() {
        for (artwork in MuseumCatalogDataSource.artworks) {
            val modules = qrCodeModules(artwork.qrCode)
            val minQuietZone = 4f * (QR_CODE_SIZE / modules.width)
            assertTrue(
                "QR_CODE_GAP ($QR_CODE_GAP) < 4 modules ($minQuietZone) for ${artwork.qrCode}",
                QR_CODE_GAP >= minQuietZone,
            )
        }
    }

    @Test
    fun qrCodeLeft_clampsToPageMarginOnNarrowFrames() {
        assertEquals(MARGIN, qrCodeLeft(frameRight = MARGIN + 50f), 0.001f)
        assertEquals(292f, qrCodeLeft(frameRight = 400f), 0.001f)
    }

    @Test
    fun catalogMetadata_hasCleanLocationsAndConsistentMediums() {
        for (artwork in MuseumCatalogDataSource.artworks) {
            assertFalse(artwork.title.contains("("))
            assertFalse(artwork.medium.contains("not recorded", ignoreCase = true))
            assertFalse(artwork.museumLocation.contains("not recorded", ignoreCase = true))
            assertFalse(artwork.museumLocation.contains("Published in", ignoreCase = true))
            assertFalse(artwork.museumLocation.contains("Google Arts & Culture", ignoreCase = true))
        }
    }
}
