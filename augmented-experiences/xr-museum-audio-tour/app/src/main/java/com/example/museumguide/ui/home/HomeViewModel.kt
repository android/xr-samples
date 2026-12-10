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
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.museumguide.MuseumAudioTourApplication
import com.example.museumguide.data.Artwork
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.xr.data.XrTourRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Screen state for the guide: the captured photo (if any) and the conversation about it. */
data class HomeUiState(
    val modelStatus: ModelStatus = ModelStatus.Checking,
    val capturedImage: Bitmap? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isGlassesConnected: Boolean = false,
    val isGlassesTourActive: Boolean = false,
    /** Latest frame from the glasses' camera while the audio tour runs. */
    val glassesFrame: Bitmap? = null,
    /** Ensures the guide is not muted when the glasses tour starts. */
    val isGuideMuted: Boolean = false,
    /** The artwork in the photo, from its poster's QR code or image, or `null` if unknown. */
    val identifiedArtwork: Artwork? = null,
) {
    /** The phone viewfinder shows the glasses' camera while the audio tour runs. */
    val isUsingGlassesCamera: Boolean
        get() = isGlassesConnected && isGlassesTourActive

    /** Questions can be asked once the artwork is identified and Gemini Nano is available. */
    val canAskQuestion: Boolean
        get() = capturedImage != null &&
            identifiedArtwork != null &&
            modelStatus == ModelStatus.Available &&
            !isGenerating
}

/**
 * Business-logic state holder: combines the tour's conversation with the glasses' state for the
 * phone screens, and passes the phone's actions to [xrTourRepository]. The repository belongs to
 * the app, not this ViewModel, so the glasses tour keeps running after the phone screens close.
 */
class HomeViewModel(val xrTourRepository: XrTourRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(
            xrTourRepository.getModelStatusStream(),
            xrTourRepository.getConversationStream(),
            xrTourRepository.glassesRepository.getConnectionStream(),
            xrTourRepository.glassesRepository.getTourActiveStream(),
            xrTourRepository.glassesRepository.getGlassesFrameStream(),
        ) { status, conversation, isGlassesConnected, isGlassesTourActive, glassesFrame ->
            HomeUiState(
                modelStatus = status,
                capturedImage = conversation.capturedImage,
                messages = conversation.messages,
                isGenerating = conversation.isGenerating,
                errorMessage = conversation.errorMessage,
                isGlassesConnected = isGlassesConnected,
                isGlassesTourActive = isGlassesTourActive,
                glassesFrame = glassesFrame,
                isGuideMuted = conversation.isGuideMuted,
                identifiedArtwork = conversation.identifiedArtwork,
            )
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), HomeUiState())

    /** Stores the new photo and has the guide introduce the artwork in it. */
    fun onPhotoCaptured(image: Bitmap) = xrTourRepository.onPhotoCaptured(image)

    /** Sends a follow-up [question] about the current photo or the collection. */
    fun askQuestion(question: String) = xrTourRepository.askQuestion(question)

    /** Clears the current photo and conversation so another photo can be taken. */
    fun retakePhoto() = xrTourRepository.retakePhoto()

    /** Mutes or unmutes the guide's spoken replies; muting also stops any reply playing. */
    fun toggleGuideMuted() = xrTourRepository.toggleGuideMuted()

    /** Asks the glasses audio tour to end. */
    fun endGlassesTour() = xrTourRepository.glassesRepository.requestEndTour()

    fun dismissError() = xrTourRepository.dismissError()

    companion object {
        /** Creates a [HomeViewModel] backed by the app's [XrTourRepository]. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY]) as MuseumAudioTourApplication
                HomeViewModel(application.xrTourRepository)
            }
        }
    }
}

/**
 * Returns the [HomeViewModel], so the main screen and the expanded conversation (separate
 * NavEntries) share one photo and conversation.
 */
@Composable
fun activityHomeViewModel(): HomeViewModel {
    val owner = checkNotNull(LocalActivity.current as? ViewModelStoreOwner) {
        "The guide screens must be hosted in a ComponentActivity"
    }
    return viewModel(viewModelStoreOwner = owner, factory = HomeViewModel.Factory)
}
