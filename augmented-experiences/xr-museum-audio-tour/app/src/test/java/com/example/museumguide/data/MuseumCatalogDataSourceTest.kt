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

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MuseumCatalogDataSourceTest {
    val artworks = MuseumCatalogDataSource.artworks

    @Test
    fun catalogNumbers_areSequentialFromOne() {
        assertEquals((1..artworks.size).toList(), artworks.map { it.catalogNumber })
    }

    @Test
    fun qrCodes_areUniqueAndCompact() {
        assertEquals(artworks.size, artworks.map { it.qrCode }.toSet().size)
        // Uppercase letters, digits, and hyphens fit QR codes' compact alphanumeric mode.
        artworks.forEach { assertTrue(it.qrCode, it.qrCode.matches(Regex("[A-Z0-9-]+"))) }
    }

    @Test
    fun ids_areUnique() {
        assertEquals(artworks.size, artworks.map { it.id }.toSet().size)
    }

    @Test
    fun everyArtwork_hasABundledUnframedImage() {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        val bundled = assets.list("artworks").orEmpty().map { "artworks/$it" }.toSet()
        val missing = artworks.map { it.assetPath }.filterNot { it in bundled }
        assertTrue("Missing images: $missing", missing.isEmpty())
    }
}
