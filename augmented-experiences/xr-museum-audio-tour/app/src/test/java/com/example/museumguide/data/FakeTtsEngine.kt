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
package com.example.museumguide.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Test double that records what it's asked to speak and whether it was stopped or closed. */
class FakeTtsEngine : TtsEngine {
    val spokenTexts = mutableListOf<String>()
    var stopCount = 0
        private set
    var isClosed = false
        private set

    override val engineStatus: StateFlow<TtsEngineStatus> = MutableStateFlow(TtsEngineStatus())

    override suspend fun checkAvailability(): TtsEngineStatus = engineStatus.value

    override suspend fun speak(text: String, onPlaybackStatus: ((String) -> Unit)?): Boolean {
        spokenTexts += text
        return true
    }

    override fun stop() {
        stopCount++
    }

    override fun close() {
        isClosed = true
    }
}
