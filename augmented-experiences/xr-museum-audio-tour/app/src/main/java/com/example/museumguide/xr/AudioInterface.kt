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
import android.media.SoundPool
import android.util.Log
import androidx.annotation.RawRes
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.museumguide.R
import com.example.museumguide.data.MlKitTtsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class Earcon(@RawRes val soundRes: Int) {
    /** Greets the visitor as the tour opens. */
    AppOpen(R.raw.earcon_app_open),

    /** Plays before an error is spoken. */
    Announcement(R.raw.earcon_announcement_alert),
}

/**
 * Speaks the guide's prompts and replies with [MlKitTtsHelper]: the on-device ML Kit GenAI voice,
 * falling back to Android's standard text-to-speech if ML Kit is unavailable.
 *
 * Messages and any earcons that introduce them play one after another in the order they're sent.
 */
class AudioInterface(val context: Context) : DefaultLifecycleObserver {
    private val ttsHelper =
        MlKitTtsHelper(context, earcons = Earcon.entries.associate { it.name to it.soundRes })

    // Messages and earcons waiting to play, and the coroutine playing them; touched only on the
    // main thread. scope is set while the activity is started.
    private val pendingCues = ArrayDeque<Cue>()
    private var speechJob: Job? = null
    private var scope: CoroutineScope? = null
    private var hasPlayedAppOpen = false

    // Plays the loading earcon right when the visitor taps, outside the speech queue; created when
    // the activity starts and released when it stops.
    private var soundPool: SoundPool? = null
    private var loadingSoundId = 0
    private var loadingStreamId = 0

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        scope = owner.lifecycleScope
        soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
            .also { loadingSoundId = it.load(context, R.raw.earcon_app_loading, 1) }
        if (!hasPlayedAppOpen) {
            hasPlayedAppOpen = true
            pendingCues.addFirst(Cue.Sound(Earcon.AppOpen))
        }
        // Logs which engine will speak: the ML Kit GenAI voice or the standard fallback.
        owner.lifecycleScope.launch {
            val status = ttsHelper.checkAvailability()
            Log.i(TAG, "TTS engine: ${status.mode} (${status.voiceOrEngineName}): ${status.detail}")
        }
        speakPendingMessages()
    }

    /** Speaks [textToSpeak] after anything queued, introduced by an [earcon] if one is given. */
    fun speak(textToSpeak: String, earcon: Earcon? = null) {
        if (earcon != null) pendingCues += Cue.Sound(earcon)
        pendingCues += Cue.Speech(textToSpeak)
        speakPendingMessages()
    }

    /** Whether speech is playing or waiting to play. */
    val isSpeaking: Boolean
        get() = pendingCues.isNotEmpty() || speechJob?.isActive == true

    /**
     * Suspends until all queued speech has finished playing. Speech only plays while the activity
     * is started, so before that this returns right away.
     */
    suspend fun awaitSpeechDone() {
        speechJob?.join()
    }

    /** Stops the current speech and the loading earcon immediately, and drops anything queued. */
    fun stop() {
        pendingCues.clear()
        speechJob?.cancel()
        speechJob = null
        ttsHelper.stop()
        stopLoadingSound()
    }

    /** Plays the loading earcon once, if it has loaded. */
    fun playLoadingSound() {
        loadingStreamId = soundPool?.play(loadingSoundId, 1f, 1f, 1, 0, 1f) ?: 0
    }

    /** Stops the loading earcon if it's playing. */
    fun stopLoadingSound() {
        soundPool?.stop(loadingStreamId)
    }

    // Plays queued messages and earcons one at a time, unless that's already happening or the
    // activity isn't started yet.
    private fun speakPendingMessages() {
        val scope = scope ?: return
        if (speechJob?.isActive == true || pendingCues.isEmpty()) return
        speechJob =
            scope.launch {
                var isAfterEarcon = false
                while (pendingCues.isNotEmpty()) {
                    val cue = pendingCues.removeFirst()
                    when (cue) {
                        is Cue.Speech ->
                            if (isAfterEarcon) {
                                ttsHelper.speakAfterEarcon(cue.text)
                            } else {
                                ttsHelper.speak(cue.text)
                            }

                        is Cue.Sound -> ttsHelper.playEarcon(cue.earcon.name)
                    }
                    isAfterEarcon = cue is Cue.Sound
                }
            }
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        stop()
        scope = null
        // Releases the TTS engines and the sound; they're created again on the next start.
        ttsHelper.close()
        soundPool?.release()
        soundPool = null
    }

    // Something to play in turn: speech, or the earcon that introduces it.
    sealed interface Cue {
        data class Speech(val text: String) : Cue
        data class Sound(val earcon: Earcon) : Cue
    }

    companion object {
        const val TAG = "AudioInterface"
    }
}
