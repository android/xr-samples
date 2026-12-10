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

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Test double that lets tests drive model status and streamed responses. */
class FakeGuideRepository : GuideRepository {
    val modelStatus = MutableStateFlow<ModelStatus>(ModelStatus.Available)

    /** Each request gets this stream; emit chunks from the test to simulate streaming. */
    var responseStream: Flow<String> = MutableSharedFlow()

    val askedQuestions = mutableListOf<Pair<List<ChatMessage>, String>>()
    val questionArtworks = mutableListOf<Artwork>()
    var isClosed = false
        private set

    override fun getModelStatusStream(): Flow<ModelStatus> = modelStatus

    override fun getAnswerStream(
        image: Bitmap,
        history: List<ChatMessage>,
        question: String,
        artwork: Artwork,
    ): Flow<String> {
        askedQuestions += history to question
        questionArtworks += artwork
        return responseStream
    }

    override fun close() {
        isClosed = true
    }
}
