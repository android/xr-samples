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
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAudioManager

@RunWith(RobolectricTestRunner::class)
class AudioFocusControllerTest {

    val audioManager: AudioManager =
        ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(AudioManager::class.java)
    val shadowAudioManager: ShadowAudioManager = shadowOf(audioManager)

    @Test
    fun requestAndAbandonAudioFocus_tracksFocusLifecycle() {
        shadowAudioManager.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        val controller = AudioFocusController(audioManager) {}

        assertTrue(controller.requestAudioFocus())
        assertTrue(controller.hasAudioFocus)
        assertNotNull(shadowAudioManager.lastAudioFocusRequest)

        controller.abandonAudioFocus()

        assertFalse(controller.hasAudioFocus)
        assertNotNull(shadowAudioManager.lastAbandonedAudioFocusRequest)
    }

    @Test
    fun abandonAudioFocus_afterTransientDuckOrLoss_stillAbandonsRequest() {
        shadowAudioManager.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        val changes = mutableListOf<Int>()
        val controller = AudioFocusController(audioManager) { changes += it }

        assertTrue(controller.requestAudioFocus())
        val listener = shadowAudioManager.lastAudioFocusRequest.listener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertFalse(controller.hasAudioFocus)
        assertEquals(listOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK), changes)

        controller.abandonAudioFocus()

        assertNotNull(shadowAudioManager.lastAbandonedAudioFocusRequest)
    }

    @Test
    fun abandonAudioFocus_afterDelayedRequest_abandonsPendingRequest() {
        shadowAudioManager.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_DELAYED)
        val controller = AudioFocusController(audioManager) {}

        assertFalse(controller.requestAudioFocus())
        assertFalse(controller.hasAudioFocus)

        controller.abandonAudioFocus()

        assertNotNull(shadowAudioManager.lastAbandonedAudioFocusRequest)
    }

    @Test
    fun permanentLoss_allowsReacquiring() {
        shadowAudioManager.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        val controller = AudioFocusController(audioManager) {}

        assertTrue(controller.requestAudioFocus())
        val listener = shadowAudioManager.lastAudioFocusRequest.listener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)
        assertFalse(controller.hasAudioFocus)

        shadowAudioManager.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        assertTrue(controller.requestAudioFocus())
        assertTrue(controller.hasAudioFocus)
    }
}
