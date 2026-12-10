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

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassesActivityLogicTest {

    @Test
    fun resolveGlassesTapAction_listeningTakesPriority() {
        assertEquals(
            GlassesTapAction.StopListening,
            resolveGlassesTapAction(
                isListeningForQuestion = true,
                isSpeaking = true,
                isAwaitingReply = true,
            ),
        )
    }

    @Test
    fun resolveGlassesTapAction_whileSpeaking_onlyStops() {
        assertEquals(
            GlassesTapAction.StopGuide,
            resolveGlassesTapAction(
                isListeningForQuestion = false,
                isSpeaking = true,
                isAwaitingReply = false,
            ),
        )
    }

    @Test
    fun resolveGlassesTapAction_whileAwaitingReply_onlyStops() {
        assertEquals(
            GlassesTapAction.StopGuide,
            resolveGlassesTapAction(
                isListeningForQuestion = false,
                isSpeaking = false,
                isAwaitingReply = true,
            ),
        )
    }

    @Test
    fun resolveGlassesTapAction_duringSilence_capturesPhoto() {
        assertEquals(
            GlassesTapAction.CapturePhoto,
            resolveGlassesTapAction(
                isListeningForQuestion = false,
                isSpeaking = false,
                isAwaitingReply = false,
            ),
        )
    }
}
