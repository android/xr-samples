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
package com.example.museumguide

import android.app.Application
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import com.example.museumguide.data.GeminiNanoGuideRepository
import com.example.museumguide.data.ImageEmbeddingArtworkMatcher
import com.example.museumguide.data.MlKitArtworkCropper
import com.example.museumguide.data.MlKitQrCodeScanner
import com.example.museumguide.data.MlKitTtsHelper
import com.example.museumguide.data.PromptTemplates
import com.example.museumguide.xr.data.DefaultGlassesRepository
import com.example.museumguide.xr.data.XrTourRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MuseumAudioTourApplication : Application() {

    // Shared by the phone screens and GlassesActivity for the life of the process, so the glasses
    // still get answers when Gemini opens GlassesActivity by voice without the phone app running.
    // https://developer.android.com/topic/architecture/data-layer#app-oriented-operations
    val xrTourRepository: XrTourRepository by lazy {
        XrTourRepository(
            guideRepository = GeminiNanoGuideRepository(
                PromptTemplates.fromResources(resources),
                assets,
            ),
            glassesRepository = DefaultGlassesRepository(this),
            guideVoice = MlKitTtsHelper(this),
            artworkCropper = MlKitArtworkCropper(),
            qrCodeScanner = MlKitQrCodeScanner(),
            artworkMatcher = ImageEmbeddingArtworkMatcher(this),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        )
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate() {
        // mediaQuery() needs this experimental flag, set before any composition starts:
        // https://developer.android.com/develop/ui/compose/layouts/adaptive/mediaquery
        ComposeUiFlags.isMediaQueryIntegrationEnabled = true
        super.onCreate()
    }
}
