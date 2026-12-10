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

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext

/** Answers the visitor's questions about the artwork they're looking at and the collection. */
interface GuideRepository {
    /** Streams Gemini Nano's availability, downloading the model if needed. */
    fun getModelStatusStream(): Flow<ModelStatus>

    /**
     * Streams an answer to [question] about [artwork] or the rest of the collection, with [history]
     * as context. Sends the artwork's collection image, or [image] if that can't be read.
     */
    fun getAnswerStream(
        image: Bitmap,
        history: List<ChatMessage>,
        question: String,
        artwork: Artwork,
    ): Flow<String>

    /** Releases the underlying model. */
    fun close()
}

/**
 * [GuideRepository] uses on-device Gemini Nano through the ML Kit GenAI Prompt API.
 */
class GeminiNanoGuideRepository(
    val promptTemplates: PromptTemplates,
    // Holds the collection's artwork images (Artwork.assetPath).
    val assets: AssetManager,
    val generativeModel: GenerativeModel = Generation.getClient(),
) : GuideRepository {

    override fun getModelStatusStream(): Flow<ModelStatus> = flow {
        emit(ModelStatus.Checking)
        when (generativeModel.checkStatus()) {
            FeatureStatus.AVAILABLE -> emit(ModelStatus.Available)

            FeatureStatus.DOWNLOADABLE,
            FeatureStatus.DOWNLOADING,
            -> {
                emit(ModelStatus.Downloading())
                generativeModel.download().collect { status ->
                    when (status) {
                        is DownloadStatus.DownloadProgress ->
                            emit(ModelStatus.Downloading(status.totalBytesDownloaded))

                        is DownloadStatus.DownloadFailed ->
                            emit(
                                ModelStatus.Unavailable(
                                    status.e.message ?: "Gemini Nano download failed.",
                                ),
                            )

                        DownloadStatus.DownloadCompleted -> emit(ModelStatus.Available)

                        else -> Unit
                    }
                }
            }

            else -> emit(ModelStatus.Unavailable("Gemini Nano isn't supported on this device."))
        }
    }

    override fun getAnswerStream(
        image: Bitmap,
        history: List<ChatMessage>,
        question: String,
        artwork: Artwork,
    ): Flow<String> = flow {
        // The collection's image is sharp and shows the whole artwork, unlike a photo of its
        // poster, which can be blurry, at an angle, or cropped.
        val catalogImage = loadArtworkImage(artwork)
        try {
            emitAll(
                generate(
                    catalogImage ?: image,
                    promptTemplates.answerQuestion(history, question, artwork),
                ),
            )
        } finally {
            // Each question loads its own copy, so it's freed once the answer is done.
            catalogImage?.recycle()
        }
    }

    override fun close() = generativeModel.close()

    /** Returns [artwork]'s image from the collection, or `null` if it can't be read. */
    suspend fun loadArtworkImage(artwork: Artwork): Bitmap? = withContext(Dispatchers.IO) {
        try {
            assets.open(artwork.assetPath).use(BitmapFactory::decodeStream)
        } catch (e: IOException) {
            Log.w(TAG, "Couldn't read ${artwork.assetPath}; sending the photo instead", e)
            null
        }
    }

    fun generate(image: Bitmap, prompt: String): Flow<String> = generativeModel
        .generateContentStream(
            generateContentRequest(ImagePart(image), TextPart(prompt)) {
                temperature = TEMPERATURE
                maxOutputTokens = MAX_OUTPUT_TOKENS
            },
        )
        .mapNotNull { chunk -> chunk.candidates.firstOrNull()?.text }

    companion object {
        const val TAG = "GuideRepository"

        // Low temperature keeps answers factual and close to the collection details. See
        // https://docs.cloud.google.com/docs/ai-ml/generative-ai/glossary#model-parameters
        const val TEMPERATURE = 0.2f
        const val MAX_OUTPUT_TOKENS = 256
    }
}
