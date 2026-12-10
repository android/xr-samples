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
package com.example.museumguide.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ExperimentalMediaQueryApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.derivedMediaQuery
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.museumguide.R
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ChatMessage.Author
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.ui.components.FullScreenImage
import com.example.museumguide.ui.components.ViewFullScreenButton
import com.example.museumguide.ui.theme.MuseumGuideTheme

val SIDE_BY_SIDE_MIN_WIDTH = 600.dp
const val PHOTO_MAX_HEIGHT_FRACTION = 0.35f
val PHOTO_HEIGHT = 220.dp

/** Full-screen view of the conversation, opened from the main screen's conversation card. */
@Composable
fun ConversationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = activityHomeViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ConversationScreen(
        uiState = uiState,
        onAskQuestion = viewModel::askQuestion,
        onDismissError = viewModel::dismissError,
        onToggleGuideMuted = viewModel::toggleGuideMuted,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMediaQueryApi::class)
@Composable
fun ConversationScreen(
    uiState: HomeUiState,
    onAskQuestion: (String) -> Unit,
    onDismissError: () -> Unit,
    onToggleGuideMuted: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(uiState.errorMessage, snackbarHostState, onDismissError)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.conversation_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_to_main),
                        )
                    }
                },
                actions = {
                    // The guide always speaks during the glasses tour, so it can't be muted then.
                    if (!uiState.isGlassesTourActive) {
                        MuteGuideButton(
                            isGuideMuted = uiState.isGuideMuted,
                            onToggleGuideMuted = onToggleGuideMuted,
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val image = uiState.capturedImage
        // Wide windows (landscape phones, tablets) put the photo beside the conversation so
        // neither is squeezed; narrow windows stack the photo on top.
        val isWideWindow by derivedMediaQuery {
            windowWidth >= SIDE_BY_SIDE_MIN_WIDTH && windowWidth > windowHeight
        }
        val isSideBySide = image != null && isWideWindow
        // One Grid whose tracks change, rather than a Row and a Column, so the photo and
        // conversation keep their saved state (draft question, full screen) on rotation.
        Grid(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .fillMaxSize(),
            config = {
                // 0.dp minimums keep Grid from asking the message list for its intrinsic size.
                val flexible = GridTrackSize.MinMax(0.dp, 1.fr)
                when {
                    isSideBySide -> {
                        column(flexible)
                        column(flexible)
                        row(flexible)
                        columnGap(16.dp)
                    }

                    image != null -> {
                        column(1f)
                        val maxHeight = constraints.maxHeight.toDp()
                        row(minOf(PHOTO_HEIGHT, maxHeight * PHOTO_MAX_HEIGHT_FRACTION))
                        row(flexible)
                    }

                    else -> {
                        column(1f)
                        row(flexible)
                    }
                }
            },
        ) {
            if (image != null) {
                ConversationPhoto(
                    image = image,
                    modifier =
                        if (isSideBySide) {
                            Modifier.fillMaxSize().padding(start = 16.dp, bottom = 16.dp)
                        } else {
                            Modifier.fillMaxSize().padding(horizontal = 16.dp)
                        },
                )
            }
            ConversationContent(uiState = uiState, onAskQuestion = onAskQuestion)
        }
    }
}

// Cropped to fill its space; the button shows the whole photo.
@Composable
fun ConversationPhoto(image: Bitmap, modifier: Modifier = Modifier) {
    var isFullScreen by rememberSerializable { mutableStateOf(false) }
    Box(modifier = modifier.clip(MaterialTheme.shapes.large)) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = stringResource(R.string.captured_photo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        ViewFullScreenButton(
            onClick = { isFullScreen = true },
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
    if (isFullScreen) {
        FullScreenImage(onDismiss = { isFullScreen = false }) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = stringResource(R.string.captured_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@PreviewScreenSizes
@Composable
fun ConversationScreenPreview() {
    // Previews don't run MuseumAudioTourApplication, which turns this on for the app.
    ComposeUiFlags.isMediaQueryIntegrationEnabled = true
    MuseumGuideTheme {
        ConversationScreen(
            uiState =
                HomeUiState(
                    modelStatus = ModelStatus.Available,
                    capturedImage = createBitmap(4, 3).apply {
                        eraseColor(android.graphics.Color.GRAY)
                    },
                    messages =
                        listOf(
                            ChatMessage(0, Author.Guide, "This is a pair of black sunglasses."),
                            ChatMessage(1, Author.Visitor, "What type of object is it?"),
                            ChatMessage(
                                2,
                                Author.Guide,
                                "It's eyewear designed to protect against UV light.",
                            ),
                        ),
                ),
            onAskQuestion = {},
            onDismissError = {},
            onToggleGuideMuted = {},
            onBack = {},
        )
    }
}
