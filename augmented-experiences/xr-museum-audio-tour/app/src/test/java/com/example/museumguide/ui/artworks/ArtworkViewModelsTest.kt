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
package com.example.museumguide.ui.artworks

import com.example.museumguide.data.DefaultArtworkRepository
import com.example.museumguide.data.MuseumCatalogDataSource
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkViewModelsTest {
    val artworks = MuseumCatalogDataSource.artworks.take(3)
    val repository = DefaultArtworkRepository(artworks)

    @Test
    fun list_exposesAllArtworks() {
        assertEquals(ArtworkListUiState(artworks), ArtworkListViewModel(repository).uiState)
    }

    @Test
    fun detail_exposesArtwork() {
        val viewModel = ArtworkDetailViewModel(artworks[1].id, repository)

        assertEquals(ArtworkDetailUiState.Success(artworks[1]), viewModel.uiState)
    }

    @Test
    fun detail_unknownId_isNotFound() {
        val viewModel = ArtworkDetailViewModel("missing", repository)

        assertEquals(ArtworkDetailUiState.NotFound, viewModel.uiState)
    }
}
