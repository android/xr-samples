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

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/** Shares the tour state between the phone screens and the glasses. */
interface GlassesRepository {
    fun getConnectionStream(): Flow<Boolean>

    fun getTourActiveStream(): Flow<Boolean>

    fun getEndTourRequestedStream(): Flow<Boolean>

    fun getGlassesFrameStream(): StateFlow<Bitmap?>

    fun getPhotoStream(): Flow<Bitmap>

    fun getFollowUpQuestionStream(): Flow<String>

    fun getAnnouncementStream(): Flow<String?>

    /** Streams whether the conversation has a photo, taken on the phone or the glasses. */
    fun getHasPhotoStream(): StateFlow<Boolean>

    fun onTourStarted()

    fun onTourEnded()

    fun requestEndTour()

    fun onGlassesFrame(frame: Bitmap)

    /**
     * Uses the next glasses frame as the photo, so it shows what was in view at the tap. Returns
     * false if the camera hasn't produced a frame yet.
     */
    fun takePhoto(): Boolean

    /** Returns the last few glasses frames, newest first, to scan for a QR code. */
    fun getRecentFrames(): List<Bitmap>

    fun askFollowUp(question: String)

    fun announce(text: String?)

    fun onPhotoChanged(hasPhoto: Boolean)

    /** Streams whether the guide is speaking a reply, so a tap on the glasses can stop it. */
    fun getGuideSpeakingStream(): StateFlow<Boolean>

    fun onGuideSpeakingChanged(isSpeaking: Boolean)

    /** Streams requests from the glasses to stop the reply being spoken. */
    fun getStopSpeakingRequestStream(): Flow<Unit>

    fun requestStopSpeaking()

    /** Streams whether the visitor tapped to skip the reply being prepared, so it isn't spoken. */
    fun getSkipReplyStream(): StateFlow<Boolean>

    fun onSkipReplyChanged(isSkipped: Boolean)
}

private object TourState {
    val isTourActive = MutableStateFlow(false)
    val isEndTourRequested = MutableStateFlow(false)
    val glassesFrame = MutableStateFlow<Bitmap?>(null)
    val recentFrames = MutableStateFlow<List<Bitmap>>(emptyList())
    val photos = MutableSharedFlow<Bitmap>(extraBufferCapacity = 1)
    val followUpQuestions = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val announcements = MutableSharedFlow<String?>(extraBufferCapacity = 8)
    val hasPhoto = MutableStateFlow(false)
    val isPhotoRequested = MutableStateFlow(false)
    val isGuideSpeaking = MutableStateFlow(false)
    val stopSpeakingRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val isReplySkipped = MutableStateFlow(false)
}

class DefaultGlassesRepository(context: Context) : GlassesRepository {
    val context: Context = context.applicationContext
    private val isTourActive = TourState.isTourActive
    private val isEndTourRequested = TourState.isEndTourRequested
    private val glassesFrame = TourState.glassesFrame
    private val photos = TourState.photos
    private val followUpQuestions = TourState.followUpQuestions
    private val announcements = TourState.announcements
    private val hasPhoto = TourState.hasPhoto
    private val isPhotoRequested = TourState.isPhotoRequested

    @OptIn(ExperimentalProjectedApi::class)
    override fun getConnectionStream(): Flow<Boolean> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return flowOf(false)
        return flow {
            emitAll(
                ProjectedContext.isProjectedDeviceConnected(context, currentCoroutineContext()),
            )
        }
            .catch { error ->
                Log.w(TAG, "Couldn't observe the glasses connection", error)
                emit(false)
            }
            .distinctUntilChanged()
    }

    override fun getTourActiveStream(): Flow<Boolean> = isTourActive.asStateFlow()

    override fun getEndTourRequestedStream(): Flow<Boolean> = isEndTourRequested.asStateFlow()

    override fun getGlassesFrameStream(): StateFlow<Bitmap?> = glassesFrame.asStateFlow()

    override fun getPhotoStream(): Flow<Bitmap> = photos.asSharedFlow()

    override fun getFollowUpQuestionStream(): Flow<String> = followUpQuestions.asSharedFlow()

    override fun getAnnouncementStream(): Flow<String?> = announcements.asSharedFlow()

    override fun getHasPhotoStream(): StateFlow<Boolean> = hasPhoto.asStateFlow()

    override fun onTourStarted() {
        isEndTourRequested.value = false
        isPhotoRequested.value = false
        glassesFrame.value = null
        TourState.recentFrames.value = emptyList()
        TourState.isReplySkipped.value = false
        isTourActive.value = true
    }

    override fun onTourEnded() {
        isTourActive.value = false
        isEndTourRequested.value = false
        isPhotoRequested.value = false
        glassesFrame.value = null
        TourState.recentFrames.value = emptyList()
        TourState.isReplySkipped.value = false
    }

    override fun requestEndTour() {
        if (isTourActive.value) isEndTourRequested.value = true
    }

    override fun onGlassesFrame(frame: Bitmap) {
        if (!isTourActive.value) return
        glassesFrame.value = frame
        TourState.recentFrames.update { (listOf(frame) + it).take(RECENT_FRAME_COUNT) }
        // The first frame after a tap becomes the photo, rather than the older frame showing then.
        if (isPhotoRequested.compareAndSet(expect = true, update = false)) photos.tryEmit(frame)
    }

    override fun takePhoto(): Boolean {
        if (glassesFrame.value == null) return false
        isPhotoRequested.value = true
        return true
    }

    override fun getRecentFrames(): List<Bitmap> = TourState.recentFrames.value

    override fun askFollowUp(question: String) {
        if (isTourActive.value) followUpQuestions.tryEmit(question)
    }

    override fun announce(text: String?) {
        if (isTourActive.value) announcements.tryEmit(text)
    }

    override fun onPhotoChanged(hasPhoto: Boolean) {
        this.hasPhoto.value = hasPhoto
    }

    override fun getGuideSpeakingStream(): StateFlow<Boolean> =
        TourState.isGuideSpeaking.asStateFlow()

    override fun onGuideSpeakingChanged(isSpeaking: Boolean) {
        TourState.isGuideSpeaking.value = isSpeaking
    }

    override fun getStopSpeakingRequestStream(): Flow<Unit> =
        TourState.stopSpeakingRequests.asSharedFlow()

    override fun requestStopSpeaking() {
        TourState.stopSpeakingRequests.tryEmit(Unit)
    }

    override fun getSkipReplyStream(): StateFlow<Boolean> = TourState.isReplySkipped.asStateFlow()

    override fun onSkipReplyChanged(isSkipped: Boolean) {
        TourState.isReplySkipped.value = isSkipped
    }

    companion object {
        const val TAG = "GlassesRepository"

        // The photo and the frames just before the tap, which are steadier if the tap shook the
        // glasses.
        const val RECENT_FRAME_COUNT = 3
    }
}
