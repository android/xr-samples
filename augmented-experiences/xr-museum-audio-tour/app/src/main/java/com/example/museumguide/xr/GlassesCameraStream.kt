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
package com.example.museumguide.xr

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.util.Log
import android.util.Range
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.annotation.RequiresApi
import androidx.camera.camera2.interop.camera2Interop
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.SessionConfig
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ExperimentalCameraProviderConfiguration
import androidx.camera.lifecycle.LifecycleCameraProvider
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.museumguide.ui.camera.toUprightBitmap
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException

/**
 * UI-logic holder that streams the glasses' camera for the tour, bound to the projected
 * [activity]'s lifecycle: it runs while the glasses are worn and stops when they're taken off.
 *
 * One [ImageAnalysis] stream feeds both the phone's viewfinder and photos ([onFrame] gets each
 * usable frame).
 */
@ExperimentalCameraProviderConfiguration
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
class GlassesCameraStream(
    val activity: ComponentActivity,
    val onFrame: (Bitmap) -> Unit,
) {
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private var isStarted = false
    private var cameraProvider: LifecycleCameraProvider? = null

    init {
        activity.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) = analysisExecutor.shutdown()
            },
        )
    }

    /** Starts streaming. Call after the glasses CAMERA permission is granted. */
    @AndroidXOptIn(ExperimentalCameraProviderConfiguration::class)
    suspend fun start() {
        if (isStarted) return
        isStarted = true
        try {
            // The activity's context is a projected context, so this provider uses the glasses'
            // camera. (The ProcessCameraProvider singleton may already be tied to the phone's.)
            val provider = LifecycleCameraProvider.createInstance(activity)
            cameraProvider = provider
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            val cameraInfo = provider.getCameraInfo(cameraSelector)
            val sessionConfig = buildSessionConfig(buildAnalysis(), queryMaxFps(cameraInfo))
            provider.bindToLifecycle(activity, cameraSelector, sessionConfig)
        } catch (e: CancellationException) {
            isStarted = false
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't start the glasses camera", e)
            isStarted = false
        }
    }

    /**
     * Returns the highest frame rate the glasses can stream at the resolution CameraX picks for
     * the requested resolution, or null if it can't be read. Supported resolutions and frame
     * rates vary by device, so they're queried at runtime. See
     * https://developer.android.com/develop/xr/jetpack-xr-sdk/access-hardware-projected-context#query-maximum-frame-rate
     */
    fun queryMaxFps(cameraInfo: CameraInfo): Int? {
        val map =
            cameraInfo.cameraCharacteristics
                .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                ?: return null
        val sizes = map.getOutputSizes(ImageFormat.YUV_420_888) ?: return null
        // Matches FALLBACK_RULE_CLOSEST_LOWER: the target size, or the largest size below it.
        val size =
            sizes.firstOrNull { it == STREAM_RESOLUTION }
                ?: sizes
                    .filter {
                        it.width <= STREAM_RESOLUTION.width && it.height <= STREAM_RESOLUTION.height
                    }
                    .maxByOrNull { it.width.toLong() * it.height }
                ?: return null
        val minFrameDurationNanos = map.getOutputMinFrameDuration(ImageFormat.YUV_420_888, size)
        if (minFrameDurationNanos <= 0) return null
        return (NANOS_PER_SECOND / minFrameDurationNanos).toInt()
    }

    /** Returns the glasses' camera stream, which passes each usable frame to [onFrame]. */
    fun buildAnalysis(): ImageAnalysis = ImageAnalysis.Builder()
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .setResolutionSelector(
            ResolutionSelector.Builder()
                // CameraX prefers 4:3, which caps the glasses' stream below STREAM_RESOLUTION.
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        STREAM_RESOLUTION,
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER,
                    ),
                )
                .build(),
        )
        .build()
        .also { analysis ->
            analysis.setAnalyzer(analysisExecutor) { image ->
                // Keeps full resolution, unlike phone photos, so artwork that fills only part of
                // the glasses' wide view keeps its detail.
                val frame =
                    runCatching {
                        image.use { it.toUprightBitmap(maxDimension = STREAM_RESOLUTION.width) }
                    }
                        .onFailure { Log.w(TAG, "Couldn't convert a glasses camera frame", it) }
                        .getOrNull()
                // The glasses' camera sends unusable frames while it warms up; the next one comes
                // soon after.
                if (frame != null && GlassesFrameValidator.isUsableFrame(frame)) {
                    activity.runOnUiThread { onFrame(frame) }
                }
            }
        }

    /**
     * Returns the camera session for [analysis], with the glasses' frame rate set on each capture
     * request. [maxFps] is null if it couldn't be read.
     */
    fun buildSessionConfig(analysis: ImageAnalysis, maxFps: Int?): SessionConfig =
        SessionConfig.Builder(analysis)
            .camera2Interop {
                // Photos are cropped on the phone, so no crop region is set here. The lower bound
                // is the target rate, capped at what this resolution supports; the upper bound
                // leaves room to catch up on delayed frames. CameraX's default range is higher
                // than the glasses support.
                val targetFps = STREAM_FPS.coerceAtMost(maxFps ?: STREAM_FPS).coerceAtLeast(1)
                captureRequest[CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE] =
                    Range(targetFps, targetFps * 2)
            }
            .build()

    companion object {
        const val TAG = "GlassesCameraStream"

        // Full HD at 1 FPS: enough detail to read a poster's QR code, often enough for a tap.
        val STREAM_RESOLUTION = Size(1920, 1080)
        const val STREAM_FPS = 1
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
