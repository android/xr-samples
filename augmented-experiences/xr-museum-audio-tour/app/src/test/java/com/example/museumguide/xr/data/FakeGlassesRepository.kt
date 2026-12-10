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
package com.example.museumguide.xr.data

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Test double that lets tests connect glasses and drive the tour, glasses frames, and photos. */
class FakeGlassesRepository : GlassesRepository {
    val isConnected = MutableStateFlow(false)
    val isTourActive = MutableStateFlow(false)
    val isEndTourRequested = MutableStateFlow(false)
    val glassesFrame = MutableStateFlow<Bitmap?>(null)
    val photos = MutableSharedFlow<Bitmap>()
    val followUpQuestions = MutableSharedFlow<String>()
    val announcements = mutableListOf<String?>()
    val hasPhoto = MutableStateFlow(false)

    override fun getConnectionStream(): Flow<Boolean> = isConnected

    override fun getTourActiveStream(): Flow<Boolean> = isTourActive

    override fun getEndTourRequestedStream(): Flow<Boolean> = isEndTourRequested

    override fun getGlassesFrameStream(): StateFlow<Bitmap?> = glassesFrame

    override fun getPhotoStream(): Flow<Bitmap> = photos

    override fun getFollowUpQuestionStream(): Flow<String> = followUpQuestions

    override fun getAnnouncementStream(): Flow<String?> = emptyFlow()

    override fun getHasPhotoStream(): StateFlow<Boolean> = hasPhoto

    override fun onTourStarted() {
        isTourActive.value = true
    }

    override fun onTourEnded() {
        isTourActive.value = false
    }

    override fun requestEndTour() {
        isEndTourRequested.value = true
    }

    override fun onGlassesFrame(frame: Bitmap) {
        glassesFrame.value = frame
    }

    override fun takePhoto(): Boolean = photos.tryEmit(glassesFrame.value ?: return false)

    val framesBeforePhoto = mutableListOf<Bitmap>()

    override fun getRecentFrames(): List<Bitmap> = framesBeforePhoto.toList()

    override fun askFollowUp(question: String) {
        followUpQuestions.tryEmit(question)
    }

    override fun announce(text: String?) {
        announcements += text
    }

    override fun onPhotoChanged(hasPhoto: Boolean) {
        this.hasPhoto.value = hasPhoto
    }

    val isGuideSpeaking = MutableStateFlow(false)
    val stopSpeakingRequests = MutableSharedFlow<Unit>()

    override fun getGuideSpeakingStream(): StateFlow<Boolean> = isGuideSpeaking

    override fun onGuideSpeakingChanged(isSpeaking: Boolean) {
        isGuideSpeaking.value = isSpeaking
    }

    override fun getStopSpeakingRequestStream(): Flow<Unit> = stopSpeakingRequests

    override fun requestStopSpeaking() {
        stopSpeakingRequests.tryEmit(Unit)
    }

    val isReplySkipped = MutableStateFlow(false)

    override fun getSkipReplyStream(): StateFlow<Boolean> = isReplySkipped

    override fun onSkipReplyChanged(isSkipped: Boolean) {
        isReplySkipped.value = isSkipped
    }
}
