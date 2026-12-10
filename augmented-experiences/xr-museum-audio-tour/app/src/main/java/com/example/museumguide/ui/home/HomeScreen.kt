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

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.museumguide.MainActivity
import com.example.museumguide.R
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ChatMessage.Author
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.ui.camera.CameraCard
import com.example.museumguide.ui.theme.MuseumGuideTheme
import com.example.museumguide.xr.PHONE_TOUR_PERMISSIONS
import com.example.museumguide.xr.hasPhoneTourPermissions
import com.example.museumguide.xr.launchGlassesTour
import com.example.museumguide.xr.missingGlassesCameraDeviceId

val LIST_PADDING = 16.dp
val CARD_SPACING = 16.dp

/** Narrowest a card column gets before the grid drops to fewer columns. */
val MIN_CARD_WIDTH = 360.dp
const val VIEWFINDER_MAX_HEIGHT_FRACTION = 0.55f
val MIN_VIEWFINDER_HEIGHT = 160.dp

/** Enough for the header, a message or two, suggested questions, and the question input. */
val MIN_CONVERSATION_HEIGHT = 260.dp

object CardKey {
    const val GLASSES = "glasses"
    const val CAMERA = "camera"
    const val CONVERSATION = "conversation"
}

/**
 * Main screen: the glasses card, which launches the glasses tour, and the camera and conversation
 * cards in a scrolling grid.
 */
@Composable
fun HomeScreen(
    onExpandConversation: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = activityHomeViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onPhotoCapture = viewModel::onPhotoCaptured,
        onAskQuestion = viewModel::askQuestion,
        onRetakePhoto = viewModel::retakePhoto,
        onDismissError = viewModel::dismissError,
        onEndGlassesTour = viewModel::endGlassesTour,
        onToggleGuideMuted = viewModel::toggleGuideMuted,
        onExpandConversation = onExpandConversation,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onPhotoCapture: (Bitmap) -> Unit,
    onAskQuestion: (String) -> Unit,
    onRetakePhoto: () -> Unit,
    onDismissError: () -> Unit,
    onEndGlassesTour: () -> Unit,
    onToggleGuideMuted: () -> Unit,
    onExpandConversation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mainActivity = LocalActivity.current as? MainActivity
    val snackbarHostState = remember { SnackbarHostState() }
    var localErrorRes by remember { mutableStateOf<Int?>(null) }
    val localError = localErrorRes?.let { stringResource(it) }

    val activityErrorRes = mainActivity?.pendingTourErrorRes
    LaunchedEffect(activityErrorRes) {
        if (activityErrorRes != null) {
            localErrorRes = activityErrorRes
            mainActivity.clearPendingTourError()
        }
    }

    ErrorSnackbarEffect(uiState.errorMessage, snackbarHostState, onDismissError)
    LaunchedEffect(localError) {
        localError?.let {
            snackbarHostState.showSnackbar(it)
            localErrorRes = null
        }
    }

    val launchTourOrShowError = {
        if (!launchGlassesTour(context)) localErrorRes = R.string.glasses_launch_failed
    }
    val launchTourOrRequestGlassesCamera = {
        val missingGlassesDeviceId = missingGlassesCameraDeviceId(context)
        if (missingGlassesDeviceId != null && mainActivity != null) {
            mainActivity.requestGlassesCameraAndLaunchTour(missingGlassesDeviceId)
        } else {
            launchTourOrShowError()
        }
    }
    val hasPermission = { permission: String ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
    // Spoken questions need the microphone; the glasses card says so until it's allowed.
    var hasMicPermission by remember {
        mutableStateOf(hasPermission(Manifest.permission.RECORD_AUDIO))
    }
    LifecycleResumeEffect(Unit) {
        hasMicPermission = hasPermission(Manifest.permission.RECORD_AUDIO)
        onPauseOrDispose {}
    }
    // Requests phone permissions first, then glasses camera permission on the phone, before
    // launching the tour so the glasses never get stuck on a permission overlay.
    val tourPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            hasMicPermission = hasPermission(Manifest.permission.RECORD_AUDIO)
            // The glasses' camera stream stops without the phone's camera permission.
            if (hasPermission(Manifest.permission.CAMERA)) {
                launchTourOrRequestGlassesCamera()
            } else {
                localErrorRes = R.string.glasses_tour_phone_camera_denied
            }
        }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        // Only the top and side insets pad the container; the bottom inset goes to the grid's
        // contentPadding so cards scroll behind the navigation bar (edge-to-edge).
        Grid(
            modifier = Modifier
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .consumeWindowInsets(innerPadding)
                .fillMaxSize(),
            config = {
                column(1f)
                // The banner row is empty (0.dp) while the model is available.
                row(GridTrackSize.Auto)
                // A 0.dp minimum stops Grid from asking the card list for its intrinsic height.
                row(GridTrackSize.MinMax(0.dp, 1.fr))
            },
        ) {
            ModelStatusBanner(uiState.modelStatus)
            // BoxWithConstraints provides the visible height that caps the camera card; a
            // scrolling Grid can't, because its height is unbounded.
            BoxWithConstraints(modifier = Modifier.gridItem(row = -1).fillMaxSize()) {
                val isMultiColumn = maxWidth >= MIN_CARD_WIDTH * 2 + CARD_SPACING + LIST_PADDING * 2
                // Keeps the whole camera card on screen on short windows, such as landscape phones.
                val maxViewfinderHeight =
                    (maxHeight * VIEWFINDER_MAX_HEIGHT_FRACTION).coerceAtLeast(
                        MIN_VIEWFINDER_HEIGHT,
                    )
                var cameraCardHeightPx by remember { mutableIntStateOf(0) }
                val density = LocalDensity.current
                // Side by side, the conversation matches the camera card's height. The camera card
                // never depends on the conversation, so there's no measurement feedback loop.
                val conversationHeight =
                    if (isMultiColumn) {
                        with(density) { cameraCardHeightPx.toDp() }.coerceAtLeast(
                            MIN_CONVERSATION_HEIGHT,
                        )
                    } else {
                        MIN_CONVERSATION_HEIGHT
                    }

                // One column on phones; camera and conversation side by side on wider windows.
                // At most two columns, since only two cards share a row.
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isMultiColumn) 2 else 1),
                    // imePadding after consumeWindowInsets only adds the keyboard height beyond
                    // the navigation bar, so the question field scrolls above the keyboard.
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        start = LIST_PADDING,
                        top = LIST_PADDING,
                        end = LIST_PADDING,
                        bottom = LIST_PADDING + innerPadding.calculateBottomPadding(),
                    ),
                    horizontalArrangement = Arrangement.spacedBy(CARD_SPACING),
                    verticalArrangement = Arrangement.spacedBy(CARD_SPACING),
                ) {
                    item(
                        key = CardKey.GLASSES,
                        contentType = CardKey.GLASSES,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        GlassesCard(
                            isGlassesConnected = uiState.isGlassesConnected,
                            isTourActive = uiState.isGlassesTourActive,
                            showMicrophoneHint = !hasMicPermission,
                            onEndTour = onEndGlassesTour,
                            onLaunch = {
                                if (hasPhoneTourPermissions(context)) {
                                    launchTourOrRequestGlassesCamera()
                                } else {
                                    tourPermissionLauncher.launch(
                                        PHONE_TOUR_PERMISSIONS.toTypedArray(),
                                    )
                                }
                            },
                        )
                    }
                    item(key = CardKey.CAMERA, contentType = CardKey.CAMERA) {
                        CameraCard(
                            capturedImage = uiState.capturedImage,
                            onPhotoCapture = onPhotoCapture,
                            onRetakePhoto = onRetakePhoto,
                            onError = { localErrorRes = it },
                            maxViewfinderHeight = maxViewfinderHeight,
                            useGlassesCamera = uiState.isUsingGlassesCamera,
                            glassesFrame = uiState.glassesFrame,
                            modifier = Modifier.onSizeChanged { cameraCardHeightPx = it.height },
                        )
                    }
                    item(key = CardKey.CONVERSATION, contentType = CardKey.CONVERSATION) {
                        ConversationCard(
                            uiState = uiState,
                            onAskQuestion = onAskQuestion,
                            onToggleGuideMuted = onToggleGuideMuted,
                            onExpand = onExpandConversation,
                            modifier = Modifier.height(conversationHeight),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassesCard(
    isGlassesConnected: Boolean,
    isTourActive: Boolean,
    onLaunch: () -> Unit,
    onEndTour: () -> Unit,
    modifier: Modifier = Modifier,
    showMicrophoneHint: Boolean = false,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painter = painterResource(R.drawable.ic_eyeglasses), contentDescription = null)
                Text(
                    text = stringResource(R.string.glasses_card_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(
                    when {
                        isTourActive -> R.string.glasses_tour_active_message
                        isGlassesConnected -> R.string.glasses_connected_message
                        else -> R.string.glasses_disconnected_message
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (showMicrophoneHint && isGlassesConnected && !isTourActive) {
                Text(
                    text = stringResource(R.string.glasses_microphone_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isTourActive) {
                OutlinedButton(onClick = onEndTour, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(R.string.end_glasses_tour))
                }
            } else {
                // Projected activities can only launch while glasses are connected.
                Button(
                    onClick = onLaunch,
                    enabled = isGlassesConnected,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.launch_glasses))
                }
            }
        }
    }
}

/** Shows the conversation in a fixed-height card; the expand icon opens the full conversation. */
@Composable
fun ConversationCard(
    uiState: HomeUiState,
    onAskQuestion: (String) -> Unit,
    onToggleGuideMuted: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Grid(
            config = {
                column(1f)
                row(GridTrackSize.Auto)
                // A 0.dp minimum stops Grid from asking the message list for its intrinsic size.
                row(GridTrackSize.MinMax(0.dp, 1.fr))
            },
        ) {
            FlexBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp),
                config = { alignItems(FlexAlignItems.Center) },
            ) {
                Text(
                    text = stringResource(R.string.conversation_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.flex { grow(1f) },
                )
                // The guide always speaks during the glasses tour, so it can't be muted then.
                if (!uiState.isGlassesTourActive) {
                    MuteGuideButton(
                        isGuideMuted = uiState.isGuideMuted,
                        onToggleGuideMuted = onToggleGuideMuted,
                    )
                }
                IconButton(onClick = onExpand) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = stringResource(R.string.expand_conversation),
                    )
                }
            }
            // Messages scroll inside the card; the card itself keeps a fixed height.
            ConversationContent(uiState = uiState, onAskQuestion = onAskQuestion)
        }
    }
}

@Composable
fun ModelStatusBanner(status: ModelStatus, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val text =
        when (status) {
            ModelStatus.Available -> return

            ModelStatus.Checking -> stringResource(R.string.model_checking)

            is ModelStatus.Downloading ->
                if (status.bytesDownloaded > 0) {
                    stringResource(
                        R.string.model_downloading_progress,
                        Formatter.formatShortFileSize(context, status.bytesDownloaded),
                    )
                } else {
                    stringResource(R.string.model_downloading)
                }

            is ModelStatus.Unavailable -> stringResource(R.string.model_unavailable, status.reason)
        }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        FlexBox(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            config = { direction(FlexDirection.Column) },
        ) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (status !is ModelStatus.Unavailable) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun HomeScreenPreview() {
    MuseumGuideTheme {
        HomeScreen(
            uiState =
                HomeUiState(
                    modelStatus = ModelStatus.Available,
                    capturedImage = createBitmap(400, 300),
                    messages =
                        listOf(
                            ChatMessage(
                                0,
                                Author.Guide,
                                "This is a ceramic vase with a floral pattern.",
                            ),
                            ChatMessage(1, Author.Visitor, "What color is the object?"),
                            ChatMessage(
                                2,
                                Author.Guide,
                                "It's mostly cobalt blue with white details.",
                            ),
                        ),
                ),
            onPhotoCapture = {},
            onAskQuestion = {},
            onRetakePhoto = {},
            onDismissError = {},
            onEndGlassesTour = {},
            onToggleGuideMuted = {},
            onExpandConversation = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GlassesCardConnectedPreview() {
    MuseumGuideTheme {
        GlassesCard(
            isGlassesConnected = true,
            isTourActive = false,
            onLaunch = {},
            onEndTour = {},
            showMicrophoneHint = true,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GlassesCardDisconnectedPreview() {
    MuseumGuideTheme {
        GlassesCard(
            isGlassesConnected = false,
            isTourActive = false,
            onLaunch = {},
            onEndTour = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GlassesCardTourActivePreview() {
    MuseumGuideTheme {
        GlassesCard(
            isGlassesConnected = true,
            isTourActive = true,
            onLaunch = {},
            onEndTour = {},
        )
    }
}
