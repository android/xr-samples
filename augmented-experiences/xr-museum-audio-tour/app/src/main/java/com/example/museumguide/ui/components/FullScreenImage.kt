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
package com.example.museumguide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.museumguide.R
import com.example.museumguide.ui.theme.MuseumGuideTheme

/** Shows a button that opens an image with [FullScreenImage], for the image's bottom-end corner. */
@Composable
fun ViewFullScreenButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = onClick, modifier = modifier.padding(8.dp)) {
        Icon(
            Icons.Default.OpenInFull,
            contentDescription = stringResource(R.string.view_full_screen),
        )
    }
}

/**
 * Shows [image] full screen on black until the close button or Back dismisses it. [image] should
 * use `ContentScale.Fit` so none of it is cropped.
 */
@Composable
fun FullScreenImage(onDismiss: () -> Unit, image: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            image()
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding(),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_full_screen),
                    tint = Color.White,
                )
            }
        }
    }
}

@Preview
@Composable
fun ViewFullScreenButtonPreview() {
    MuseumGuideTheme {
        ViewFullScreenButton(onClick = {})
    }
}

@Preview
@Composable
fun FullScreenImagePreview() {
    MuseumGuideTheme {
        FullScreenImage(onDismiss = {}) {
            Text("Artwork", color = Color.White)
        }
    }
}
