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

import android.app.Application
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

const val EARCON = "[loading]"
const val EARCON_RES_ID = 42

@OptIn(ExperimentalCoroutinesApi::class)
class MlKitTtsHelperTest {

    @Test
    fun speak_whenSystemTtsSpeakReturnsError_isUnavailable() = runTest {
        val fakeTts = FakeSystemTextToSpeech(speakResult = TextToSpeech.ERROR)
        val helper = createFallbackOnlyHelper(fakeTts)

        val succeeded = helper.speak("Hello fallback")

        assertFalse(succeeded)
        assertEquals(TtsEngineMode.UNAVAILABLE, helper.engineStatus.value.mode)
        assertTrue(helper.engineStatus.value.detail.contains("Android System TTS playback failed"))
    }

    @Test
    fun speak_whenSystemTtsReportsUtteranceError_isUnavailable() = runTest {
        val fakeTts = FakeSystemTextToSpeech(speakResult = TextToSpeech.SUCCESS)
        val helper = createFallbackOnlyHelper(fakeTts)

        val speakDeferred = async { helper.speak("Hello error") }
        runCurrent()

        // The system voice is speaking until it reports the error.
        assertEquals(TtsEngineMode.SYSTEM_TTS_FALLBACK, helper.engineStatus.value.mode)

        fakeTts.dispatchError(
            fakeTts.spokenUtteranceIds.single(),
            errorCode = TextToSpeech.ERROR_SYNTHESIS,
        )
        assertFalse(speakDeferred.await())
        assertEquals(TtsEngineMode.UNAVAILABLE, helper.engineStatus.value.mode)
        val detail = helper.engineStatus.value.detail
        assertTrue(detail.contains("code ${TextToSpeech.ERROR_SYNTHESIS}"))
    }

    // Leaves only the system voice, so these tests cover the fallback path.
    fun createFallbackOnlyHelper(
        fakeTts: FakeSystemTextToSpeech,
        earcons: Map<String, Int> = emptyMap(),
    ): MlKitTtsHelper = MlKitTtsHelper(
        context = Application(),
        locale = Locale.US,
        mlKitClientFactory = { throw IllegalStateException("ML Kit unavailable") },
        textToSpeechInitializer = { _, enginePackage ->
            if (enginePackage == null) fakeTts else null
        },
        earcons = earcons,
    )

    @Test
    fun playEarcon_withoutMlKit_playsItWithTheSystemVoice() = runTest {
        val fakeTts = FakeSystemTextToSpeech()
        val helper = createFallbackOnlyHelper(fakeTts, earcons = mapOf(EARCON to EARCON_RES_ID))

        val playDeferred = async { helper.playEarcon(EARCON) }
        runCurrent()
        fakeTts.dispatchDone(fakeTts.spokenUtteranceIds.single())

        assertTrue(playDeferred.await())
        assertEquals(mapOf(EARCON to EARCON_RES_ID), fakeTts.addedEarcons)
        assertEquals(listOf(EARCON), fakeTts.playedEarcons)
    }

    @Test
    fun playEarcon_unregisteredName_doesNotPlay() = runTest {
        val fakeTts = FakeSystemTextToSpeech()
        val helper = createFallbackOnlyHelper(fakeTts)

        assertFalse(helper.playEarcon(EARCON))
        assertTrue(fakeTts.playedEarcons.isEmpty())
    }

    class FakeSystemTextToSpeech(val speakResult: Int = TextToSpeech.SUCCESS) :
        TextToSpeech(null, null) {

        var activeListener: UtteranceProgressListener? = null
            private set
        val spokenUtteranceIds = mutableListOf<String>()
        val addedEarcons = mutableMapOf<String, Int>()
        val playedEarcons = mutableListOf<String>()

        override fun addEarcon(earcon: String, packagename: String?, resourceId: Int): Int {
            addedEarcons[earcon] = resourceId
            return SUCCESS
        }

        override fun playEarcon(
            earcon: String,
            queueMode: Int,
            params: Bundle?,
            utteranceId: String?,
        ): Int {
            playedEarcons += earcon
            if (utteranceId != null) spokenUtteranceIds += utteranceId
            return speakResult
        }

        override fun getDefaultEngine(): String = "com.google.android.tts"

        override fun setLanguage(loc: Locale?): Int = LANG_AVAILABLE

        override fun setOnUtteranceProgressListener(listener: UtteranceProgressListener?): Int {
            activeListener = listener
            return SUCCESS
        }

        override fun speak(
            text: CharSequence?,
            queueMode: Int,
            params: Bundle?,
            utteranceId: String?,
        ): Int {
            if (utteranceId != null) {
                spokenUtteranceIds.add(utteranceId)
            }
            return speakResult
        }

        override fun stop(): Int = SUCCESS

        override fun shutdown() = Unit

        fun dispatchDone(utteranceId: String) {
            activeListener?.onDone(utteranceId)
        }

        fun dispatchError(utteranceId: String, errorCode: Int) {
            activeListener?.onError(utteranceId, errorCode)
        }
    }
}
