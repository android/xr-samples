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

/** Test double that returns [artwork] for every photo and records what it's asked to do. */
class FakeArtworkMatcher : ArtworkMatcher {
    var artwork: Artwork? = null
    val photos = mutableListOf<Bitmap>()
    var isPrepared = false
        private set

    override suspend fun prepare() {
        isPrepared = true
    }

    override suspend fun findArtwork(photo: Bitmap): Artwork? {
        photos += photo
        return artwork
    }

    override fun close() = Unit
}
