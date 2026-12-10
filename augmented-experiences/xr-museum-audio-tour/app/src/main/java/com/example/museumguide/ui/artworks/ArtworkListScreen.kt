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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.museumguide.R
import com.example.museumguide.data.Artwork
import com.example.museumguide.data.MuseumCatalogDataSource
import com.example.museumguide.ui.print.printArtwork
import com.example.museumguide.ui.theme.MuseumGuideTheme

val MIN_CARD_WIDTH = 300.dp
val CARD_IMAGE_HEIGHT = 240.dp

// Crops a little above center: faces and subjects in portraits tend to sit in the upper half.
val CARD_IMAGE_ALIGNMENT = BiasAlignment(horizontalBias = 0f, verticalBias = -0.4f)

@Composable
fun ArtworkListScreen(
    onArtworkClick: (Artwork) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtworkListViewModel = viewModel(factory = ArtworkListViewModel.Factory),
) {
    val context = LocalContext.current
    ArtworkListScreen(
        uiState = viewModel.uiState,
        onArtworkClick = onArtworkClick,
        onPrintAll = { printArtwork(context, viewModel.uiState.artworks) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtworkListScreen(
    uiState: ArtworkListUiState,
    onArtworkClick: (Artwork) -> Unit,
    onPrintAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.artwork_title)) },
                actions = {
                    // Prints every artwork's wall poster, one per page.
                    IconButton(onClick = onPrintAll) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = stringResource(R.string.print_all_posters),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        // Adaptive columns: one on phones, more as the window widens.
        LazyVerticalGrid(
            columns = GridCells.Adaptive(MIN_CARD_WIDTH),
            state = rememberLazyGridState(),
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            // Insets go in contentPadding so cards scroll behind the system bars.
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(uiState.artworks, key = { it.id }, contentType = { "artwork" }) { artwork ->
                ArtworkCard(artwork = artwork, onClick = { onArtworkClick(artwork) })
            }
        }
    }
}

@Composable
fun ArtworkCard(artwork: Artwork, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        // AsyncImage decodes off the main thread, so the grid keeps scrolling smoothly.
        AsyncImage(
            model = artworkImageUri(artwork),
            contentDescription = artwork.title,
            contentScale = ContentScale.Crop,
            alignment = CARD_IMAGE_ALIGNMENT,
            modifier = Modifier
                .fillMaxWidth()
                .height(CARD_IMAGE_HEIGHT),
        )
        // Title and artist only, so the card is mostly artwork; the detail view has the rest.
        FlexBox(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            config = { direction(FlexDirection.Column) },
        ) {
            Text(
                text = artwork.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artwork.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun artworkImageUri(artwork: Artwork): String =
    "file:///android_asset/${artwork.assetPath}"

@PreviewScreenSizes
@Composable
fun ArtworkListScreenPreview() {
    MuseumGuideTheme {
        ArtworkListScreen(
            uiState = ArtworkListUiState(MuseumCatalogDataSource.artworks),
            onArtworkClick = {},
            onPrintAll = {},
        )
    }
}
