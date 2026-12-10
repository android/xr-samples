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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.museumguide.data.Artwork
import com.example.museumguide.data.ArtworkRepository
import com.example.museumguide.data.DefaultArtworkRepository

/** Screen state for the artwork list. */
data class ArtworkListUiState(val artworks: List<Artwork>)

/** State holder for the artwork list. */
class ArtworkListViewModel(repository: ArtworkRepository) : ViewModel() {
    val uiState = ArtworkListUiState(repository.getArtworks())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ArtworkListViewModel(DefaultArtworkRepository()) }
        }
    }
}

/** Screen state for a single artwork's details. */
sealed interface ArtworkDetailUiState {
    data object NotFound : ArtworkDetailUiState
    data class Success(val artwork: Artwork) : ArtworkDetailUiState
}

/** State holder for one art piece's details. */
class ArtworkDetailViewModel(artworkId: String, repository: ArtworkRepository) : ViewModel() {
    val uiState: ArtworkDetailUiState =
        repository.getArtwork(artworkId)?.let { artwork -> ArtworkDetailUiState.Success(artwork) }
            ?: ArtworkDetailUiState.NotFound

    companion object {
        /** [CreationExtras] key for the ID of the artwork that [ArtworkDetailViewModel] shows. */
        val ARTWORK_ID_KEY = CreationExtras.Key<String>()

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ArtworkDetailViewModel(
                    artworkId = checkNotNull(this[ARTWORK_ID_KEY]) { "Missing ARTWORK_ID_KEY" },
                    repository = DefaultArtworkRepository(),
                )
            }
        }

        /** Creation extras that pass [artworkId] to [Factory]. */
        fun creationExtras(artworkId: String): CreationExtras =
            MutableCreationExtras().apply { set(ARTWORK_ID_KEY, artworkId) }
    }
}
