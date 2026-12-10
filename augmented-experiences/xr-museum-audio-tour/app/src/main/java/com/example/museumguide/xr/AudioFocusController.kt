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

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi

/**
 * Holds the phone's audio focus for a projected activity.
 *
 * On intelligent eyewear, the system routes touchpad input to the projected activity that holds
 * audio focus. Request focus once the activity is resumed and abandon it in `onStop`; focus
 * requested earlier might not be credited, so taps could be ignored. Holding focus matters because
 * [android.speech.tts.TextToSpeech] plays under the TTS engine's UID, so between prompts the system
 * might see no playback from this app.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class AudioFocusController(
    val hostAudioManager: AudioManager,
    val onFocusChanged: (Int) -> Unit,
) {
    constructor(context: Context, onFocusChanged: (Int) -> Unit) : this(
        hostAudioManager = resolveHostContext(context).getSystemService(AudioManager::class.java),
        onFocusChanged = onFocusChanged,
    )

    val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    @Volatile
    var hasAudioFocus: Boolean = false
        private set

    private val focusChangeListener =
        AudioManager.OnAudioFocusChangeListener { focusChange ->
            hasAudioFocus = when (focusChange) {
                AudioManager.AUDIOFOCUS_GAIN,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
                -> true

                else -> false
            }
            onFocusChanged(focusChange)
        }

    private val focusRequest: AudioFocusRequest =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()

    /** Requests audio focus; call once the activity is resumed. */
    fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true
        hasAudioFocus = hostAudioManager.requestAudioFocus(focusRequest) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    /** Abandons focus. This also clears a delayed or ducked request. */
    fun abandonAudioFocus() {
        hostAudioManager.abandonAudioFocusRequest(focusRequest)
        hasAudioFocus = false
    }

    companion object {
        /**
         * Returns the phone's context, whose [AudioManager] uses the phone's main audio focus
         * stack, even when [context] is a projected context.
         */
        @OptIn(ExperimentalProjectedApi::class)
        fun resolveHostContext(context: Context): Context = try {
            ProjectedContext.createHostDeviceContext(context)
        } catch (e: IllegalStateException) {
            context.createDeviceContext(Context.DEVICE_ID_DEFAULT)
        }
    }
}
