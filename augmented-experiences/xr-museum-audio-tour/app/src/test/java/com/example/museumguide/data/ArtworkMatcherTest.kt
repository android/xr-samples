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
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

// Robolectric's native graphics draw real pixels, so the rotate() tests can check where they land.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtworkMatcherTest {
    val first = MuseumCatalogDataSource.artworks[0]
    val second = MuseumCatalogDataSource.artworks[1]
    val third = MuseumCatalogDataSource.artworks[2]

    @Test
    fun chooseMatch_clearlyClosestAndSimilarEnough_returnsIt() {
        val similarities = listOf(
            ArtworkSimilarity(first, 0.40),
            ArtworkSimilarity(second, MIN_MATCH_SIMILARITY + 0.2),
            ArtworkSimilarity(third, 0.35),
        )

        assertEquals(second, chooseMatch(similarities))
    }

    @Test
    fun chooseMatch_notSimilarEnough_returnsNull() {
        val similarities = listOf(
            ArtworkSimilarity(first, MIN_MATCH_SIMILARITY - 0.01),
            ArtworkSimilarity(second, 0.1),
        )

        assertNull(chooseMatch(similarities))
    }

    @Test
    fun chooseMatch_runnerUpTooClose_returnsNull() {
        val similarities = listOf(
            ArtworkSimilarity(first, 0.80),
            ArtworkSimilarity(second, 0.80 - MIN_MATCH_MARGIN / 2),
        )

        assertNull(chooseMatch(similarities))
    }

    @Test
    fun chooseMatch_onlyOneArtwork_returnsItIfSimilarEnough() {
        assertEquals(first, chooseMatch(listOf(ArtworkSimilarity(first, 0.9))))
    }

    @Test
    fun chooseMatch_noArtwork_returnsNull() {
        assertNull(chooseMatch(emptyList()))
    }

    @Test
    fun rotate_byQuarterTurn_swapsWidthAndHeight() {
        val wide = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)

        val turned = ImageEmbeddingArtworkMatcher.rotate(wide, 90f)

        assertEquals(2, turned.width)
        assertEquals(4, turned.height)
    }

    @Test
    fun rotate_clockwise_movesTheTopLeftCornerToTheTopRight() {
        val image = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)
        image.setPixel(0, 0, Color.RED)

        val turned = ImageEmbeddingArtworkMatcher.rotate(image, 90f)

        assertEquals(Color.RED, turned.getPixel(turned.width - 1, 0))
    }

    @Test
    fun rotate_byZero_returnsTheImageItself() {
        val image = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)

        assertSame(image, ImageEmbeddingArtworkMatcher.rotate(image, 0f))
    }
}
