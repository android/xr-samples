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
package com.example.museumguide.ui.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import android.util.Size
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.museumguide.R
import java.io.IOException
import java.util.concurrent.Executor
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/** Aspect ratio of the viewfinder and captured photo inside the camera card. */
const val VIEWFINDER_ASPECT_RATIO = 4f / 3f

private const val TAG = "CameraCapture"

// How far the phone camera starts zoomed into the center of the view, like the glasses' camera.
const val PHONE_CENTER_ZOOM = 1.5f

// Matches the 4:3 viewfinder; photos are downscaled to MAX_IMAGE_DIMENSION anyway.
val CAPTURE_TARGET_RESOLUTION = Size(1280, 960)

/**
 * UI-logic state holder for CameraX capture. Composition-scoped, so it can safely hold the
 * [LifecycleCameraController].
 */
@Stable
class CameraCaptureState(context: Context) {
    val controller =
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureResolutionSelector =
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            CAPTURE_TARGET_RESOLUTION,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                        ),
                    )
                    .build()
        }
    val mainExecutor: Executor = ContextCompat.getMainExecutor(context)

    // Held for the whole capture, so a second press while one is running is dropped, not queued.
    private val captureMutex = Mutex()

    var isCapturing by mutableStateOf(false)
        private set

    /**
     * Takes a photo and returns it upright, or `null` if a capture is already running. Throws
     * if the camera isn't ready, the capture fails, or the frame can't be converted.
     */
    suspend fun capture(): Bitmap? {
        if (!captureMutex.tryLock()) return null
        isCapturing = true
        try {
            return controller.takePicture(mainExecutor).use { image ->
                withContext(Dispatchers.Default) { image.toUprightBitmap() }
            }
        } finally {
            // Also runs on cancellation, so the button can't stay disabled.
            isCapturing = false
            captureMutex.unlock()
        }
    }
}

/**
 * Suspends until [CameraController.takePicture] delivers a frame. CameraX only ships a
 * suspending takePicture for the ImageCapture use case, not for [CameraController].
 */
suspend fun CameraController.takePicture(executor: Executor): ImageProxy =
    suspendCancellableCoroutine { continuation ->
        takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    // Closes the frame if the caller was cancelled while the camera was busy.
                    continuation.resume(image) { _, frame, _ -> frame.close() }
                }

                override fun onError(exception: ImageCaptureException) {
                    continuation.resumeWithException(exception)
                }
            },
        )
    }

@Composable
fun rememberCameraCaptureState(): CameraCaptureState {
    val context = LocalContext.current
    return remember(context) { CameraCaptureState(context) }
}

/**
 * Shows the camera viewfinder, or the captured photo, above a button that takes or retakes it.
 *
 * [maxViewfinderHeight] lets the parent fit every card on screen. With [useGlassesCamera], the
 * viewfinder shows [glassesFrame] from the glasses' camera and the phone camera is released.
 */
@Composable
fun CameraCard(
    capturedImage: Bitmap?,
    onPhotoCapture: (Bitmap) -> Unit,
    onRetakePhoto: () -> Unit,
    onError: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxViewfinderHeight: Dp = Dp.Infinity,
    useGlassesCamera: Boolean = false,
    glassesFrame: Bitmap? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    val captureState = rememberCameraCaptureState()
    var hasCameraPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var permissionDenied by rememberSerializable { mutableStateOf(false) }
    var permissionRequested by rememberSerializable { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
            permissionDenied = !granted
        }
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val bitmap =
                        try {
                            context.contentResolver.decodeScaledBitmap(uri)
                        } catch (e: IOException) {
                            Log.w(TAG, "Couldn't decode the picked photo", e)
                            null
                        } catch (e: SecurityException) {
                            Log.w(TAG, "Lost access to the picked photo", e)
                            null
                        }
                    if (bitmap != null) {
                        onPhotoCapture(bitmap)
                    } else {
                        onError(R.string.photo_load_failed)
                    }
                }
            }
        }

    val launchPhotoPicker = {
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }
    // Picks up changes to permissions in Settings while the app was paused.
    LifecycleResumeEffect(Unit) {
        hasCameraPermission = context.hasCameraPermission()
        if (hasCameraPermission) permissionDenied = false
        onPauseOrDispose {}
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.extraSmall,
            ) {
                Text(
                    // Reflects whether the viewfinder shows the live preview or the captured photo.
                    text = stringResource(
                        when {
                            capturedImage != null -> R.string.captured_photo_label
                            useGlassesCamera -> R.string.glasses_camera_label
                            else -> R.string.live_camera
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            // Full width at 4:3, but capped so the screen can fit; FILL_CENTER crops the preview.
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxViewfinderHeight)
                        .widthBasedAspectRatio(VIEWFINDER_ASPECT_RATIO)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.inverseSurface),
            ) {
                when {
                    capturedImage != null ->
                        Image(
                            bitmap = capturedImage.asImageBitmap(),
                            contentDescription = stringResource(R.string.captured_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )

                    useGlassesCamera ->
                        if (glassesFrame != null) {
                            Image(
                                bitmap = glassesFrame.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.glasses_viewfinder_connecting),
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                            )
                        }

                    hasCameraPermission -> CameraViewfinder(captureState)

                    permissionDenied ->
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(R.string.camera_permission_denied),
                                // inverseSurface is light in dark theme, so use its paired colors.
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(
                                onClick = launchPhotoPicker,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.inversePrimary,
                                ),
                            ) {
                                Text(stringResource(R.string.choose_photo))
                            }
                        }

                    else ->
                        Text(
                            text = stringResource(R.string.camera_permission_prompt),
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                        )
                }
            }
            if (capturedImage == null) {
                FilledTonalButton(
                    onClick = {
                        when {
                            useGlassesCamera ->
                                glassesFrame?.let(onPhotoCapture)
                                    ?: onError(R.string.capture_failed)

                            hasCameraPermission ->
                                scope.launch {
                                    val onCaptureFailed = { e: Exception ->
                                        Log.w(TAG, "Couldn't take the photo", e)
                                        onError(R.string.capture_failed)
                                    }
                                    try {
                                        captureState.capture()?.let(onPhotoCapture)
                                    } catch (e: CancellationException) {
                                        // A subclass of IllegalStateException, so it's rethrown
                                        // before that clause can catch it.
                                        throw e
                                    } catch (e: ImageCaptureException) {
                                        onCaptureFailed(e)
                                    } catch (e: IllegalStateException) {
                                        // Tapped before the camera finished binding.
                                        onCaptureFailed(e)
                                    } catch (e: IllegalArgumentException) {
                                        // The frame couldn't be turned into a Bitmap.
                                        onCaptureFailed(e)
                                    } catch (e: UnsupportedOperationException) {
                                        // The frame's format can't be converted.
                                        onCaptureFailed(e)
                                    }
                                }

                            // Asks for the camera on the first tap, when it's in context.
                            !permissionRequested -> {
                                permissionRequested = true
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }

                            activity?.shouldShowRequestPermissionRationale(
                                Manifest.permission.CAMERA,
                            ) == true ->
                                permissionLauncher.launch(Manifest.permission.CAMERA)

                            // Permanently denied: no system dialog, so offer the picker.
                            else -> launchPhotoPicker()
                        }
                    },
                    enabled =
                        if (useGlassesCamera) glassesFrame != null else !captureState.isCapturing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(R.string.identify_artwork),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            } else {
                FilledTonalButton(onClick = onRetakePhoto, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(R.string.retake_photo),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

// Only composed while the live preview is visible, so the camera is released after capture.
@Composable
fun CameraViewfinder(state: CameraCaptureState, modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    DisposableEffect(state, lifecycleOwner) {
        state.controller.bindToLifecycle(lifecycleOwner)
        // Starts zoomed into the center of the view, toward the artwork.
        state.controller.initializationFuture.addListener(
            { state.controller.setZoomRatio(PHONE_CENTER_ZOOM) },
            ContextCompat.getMainExecutor(context),
        )
        onDispose { state.controller.unbind() }
    }
    AndroidView(
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                controller = state.controller
            }
        },
        modifier = modifier.fillMaxSize(),
    )
}

fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

// Height = width / ratio, clamped to the max height.
fun Modifier.widthBasedAspectRatio(ratio: Float): Modifier =
    layout { measurable, constraints ->
        val height = (constraints.maxWidth / ratio).roundToInt()
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
