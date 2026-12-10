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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlexAlignSelf
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.museumguide.R
import com.example.museumguide.data.Artwork
import com.example.museumguide.data.MuseumCatalogDataSource
import com.example.museumguide.ui.components.FullScreenImage
import com.example.museumguide.ui.components.ViewFullScreenButton
import com.example.museumguide.ui.print.printArtwork
import com.example.museumguide.ui.theme.MuseumGuideTheme

const val MAX_CONTENT_WIDTH_DP = 720
const val IMAGE_MAX_HEIGHT_DP = 360

@Composable
fun ArtworkDetailScreen(
    artworkId: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtworkDetailViewModel =
        viewModel(
            key = artworkId,
            factory = ArtworkDetailViewModel.Factory,
            extras = ArtworkDetailViewModel.creationExtras(artworkId),
        ),
) {
    val context = LocalContext.current
    ArtworkDetailScreen(
        uiState = viewModel.uiState,
        showBackButton = showBackButton,
        onBack = onBack,
        onPrint = { artwork -> printArtwork(context, listOf(artwork)) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtworkDetailScreen(
    uiState: ArtworkDetailUiState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onPrint: (Artwork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = (uiState as? ArtworkDetailUiState.Success)?.artwork?.title.orEmpty()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_artworks),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentModifier =
            Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        when (uiState) {
            ArtworkDetailUiState.NotFound ->
                Text(
                    stringResource(R.string.artwork_not_found),
                    modifier = contentModifier.wrapContentSize(),
                )

            is ArtworkDetailUiState.Success -> {
                // Saved per artwork: full screen stays open on rotation but doesn't carry over.
                var isFullScreen by rememberSerializable(uiState.artwork.id) {
                    mutableStateOf(false)
                }
                // Capped width keeps lines readable on tablets and unfolded foldables. Scrolling
                // comes before the centering, so the empty margins on wide screens scroll too.
                ArtworkDetails(
                    artwork = uiState.artwork,
                    onViewFullScreen = { isFullScreen = true },
                    onPrint = { onPrint(uiState.artwork) },
                    modifier = contentModifier
                        .verticalScroll(rememberScrollState())
                        .wrapContentWidth()
                        .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                        .padding(16.dp),
                )
                if (isFullScreen) {
                    FullScreenImage(onDismiss = { isFullScreen = false }) {
                        AsyncImage(
                            model = artworkImageUri(uiState.artwork),
                            contentDescription = uiState.artwork.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArtworkDetails(
    artwork: Artwork,
    onViewFullScreen: () -> Unit,
    onPrint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlexBox(
        modifier = modifier,
        config = {
            direction(FlexDirection.Column)
            gap(12.dp)
        },
    ) {
        // Sized to the painting's own shape, up to the max height, so there's no mat around it.
        // Box overlays the full-screen button on the painting.
        Box(modifier = Modifier.flex { alignSelf(FlexAlignSelf.Center) }) {
            AsyncImage(
                model = artworkImageUri(artwork),
                contentDescription = artwork.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .heightIn(max = IMAGE_MAX_HEIGHT_DP.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(
                        onClickLabel = stringResource(R.string.view_full_screen),
                        onClick = onViewFullScreen,
                    ),
            )
            ViewFullScreenButton(
                onClick = onViewFullScreen,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
        FlexBox(
            config = {
                direction(FlexDirection.Column)
                gap(8.dp)
            },
        ) {
            Text(
                text = stringResource(R.string.artwork_number, artwork.catalogNumber),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${artwork.artist} (${artwork.artistLifespan}) • ${artwork.yearPainted}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${artwork.movement} • ${artwork.museumLocation}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onPrint, modifier = Modifier.fillMaxWidth()) {
            Icon(
                Icons.Default.Print,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.print_poster))
        }
        DetailSection(
            title = stringResource(R.string.section_type_medium),
            body = "${artwork.artworkType}\n${artwork.medium} • ${artwork.dimensions}",
        )
        DetailSection(
            title = stringResource(R.string.section_about_artwork),
            body = artwork.artworkSummary,
        )
        DetailSection(
            title = stringResource(R.string.section_about_artist),
            body = artwork.artistBio,
        )
        DetailSection(
            title = stringResource(R.string.section_what_to_look_for),
            body = artwork.visualDescriptors,
        )
    }
}

@Composable
fun DetailSection(title: String, body: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        FlexBox(
            modifier = Modifier.padding(16.dp),
            config = {
                direction(FlexDirection.Column)
                gap(4.dp)
            },
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@PreviewScreenSizes
@Composable
fun ArtworkDetailScreenPreview() {
    MuseumGuideTheme {
        ArtworkDetailScreen(
            uiState =
                ArtworkDetailUiState.Success(MuseumCatalogDataSource.artworks[1]),
            showBackButton = true,
            onBack = {},
            onPrint = {},
        )
    }
}
