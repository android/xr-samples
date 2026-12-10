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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.Embedding
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageembedder.ImageEmbedder
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// MediaPipe's MobileNet V3 image embedder, from
// https://ai.google.dev/edge/mediapipe/solutions/vision/image_embedder#models
const val IMAGE_EMBEDDER_MODEL = "image_embedder.tflite"

// A photo matches a piece of art only if they're this similar (cosine similarity, -1 to 1)...
const val MIN_MATCH_SIMILARITY = 0.55

// ...and the next closest artwork is at least this much less similar.
const val MIN_MATCH_MARGIN = 0.03

// Photos are compared whole and zoomed in on the middle, where the visitor aims the camera.
val MATCH_PHOTO_ZOOMS = listOf(1f, 1.5f, 2f)

// Posters of wide artwork are printed sideways, so each image is also compared turned both ways.
val MATCH_ROTATIONS = listOf(0f, 90f, 270f)

/** Pairs a piece of art with how similar it is to the photo. */
data class ArtworkSimilarity(val artwork: Artwork, val similarity: Double)

/**
 * Returns the most similar artwork if it's similar enough and clearly closer than the next one, or
 * `null` otherwise.
 */
fun chooseMatch(similarities: List<ArtworkSimilarity>): Artwork? {
    val ranked = similarities.sortedByDescending { it.similarity }
    val best = ranked.firstOrNull() ?: return null
    if (best.similarity < MIN_MATCH_SIMILARITY) return null
    val runnerUp = ranked.getOrNull(1)?.similarity ?: return best.artwork
    return best.artwork.takeIf { best.similarity - runnerUp >= MIN_MATCH_MARGIN }
}

/**
 * Finds which collection artwork is in a photo by comparing the photo with the collection's own
 * images.
 *
 * This is a custom interface. [ImageEmbeddingArtworkMatcher] implements it with MediaPipe.
 */
interface ArtworkMatcher : AutoCloseable {
    /** Gets ready to match, so the first [findArtwork] doesn't have to wait. */
    suspend fun prepare()

    /** Returns the collection artwork in [photo], or `null` if no artwork is a clear match. */
    suspend fun findArtwork(photo: Bitmap): Artwork?
}

/**
 * Matches photos to the collection using MediaPipe image embeddings:
 * https://ai.google.dev/edge/mediapipe/solutions/vision/image_embedder/android
 */
class ImageEmbeddingArtworkMatcher(
    val context: Context,
    val artworks: List<Artwork> = MuseumCatalogDataSource.artworks,
    val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ArtworkMatcher {
    // The embedder isn't thread-safe, and the collection is only embedded once.
    private val mutex = Mutex()
    private var embedder: ImageEmbedder? = null
    private var collectionEmbeddings: List<Pair<Artwork, Embedding>>? = null

    // Set by close(). If a match is running then, the embedder is closed when it finishes.
    @Volatile private var isClosed = false

    override suspend fun prepare() {
        withEmbedder { collectionEmbeddings() }
    }

    override suspend fun findArtwork(photo: Bitmap): Artwork? = withEmbedder {
        val collection = collectionEmbeddings()
        val photoEmbeddings = MATCH_PHOTO_ZOOMS.mapNotNull { zoom ->
            val crop = cropCenter(photo, zoom)
            try {
                embed(crop)
            } finally {
                if (crop !== photo) crop.recycle()
            }
        }
        val similarities = artworks.mapNotNull { artwork ->
            // The closest of the artwork's turned images to any of the photo's zooms.
            collection.filter { it.first == artwork }
                .flatMap { (_, embedding) ->
                    photoEmbeddings.map { ImageEmbedder.cosineSimilarity(it, embedding) }
                }
                .maxOrNull()
                ?.let { ArtworkSimilarity(artwork, it) }
        }
        val closest = similarities.sortedByDescending { it.similarity }.take(3)
            .joinToString { (artwork, similarity) ->
                "%s %.3f".format(Locale.US, artwork.id, similarity)
            }
        Log.i(TAG, "Closest: $closest")
        chooseMatch(similarities)
    }

    override fun close() {
        isClosed = true
        releaseIfClosed()
    }

    // Runs [block] with the embedder on [dispatcher], or returns `null` once closed.
    private suspend fun <T> withEmbedder(block: () -> T): T? = try {
        withContext(dispatcher) { mutex.withLock { if (isClosed) null else block() } }
    } finally {
        releaseIfClosed()
    }

    // Closes the embedder after close(), unless a match is still running; that match calls this
    // again when it finishes.
    private fun releaseIfClosed() {
        if (!isClosed || !mutex.tryLock()) return
        try {
            embedder?.close()
            embedder = null
            collectionEmbeddings = null
        } finally {
            mutex.unlock()
        }
    }

    // Returns the collection's embeddings, embedding the images the first time. Call with the
    // mutex held.
    private fun collectionEmbeddings(): List<Pair<Artwork, Embedding>> =
        collectionEmbeddings ?: embedCollection().also { collectionEmbeddings = it }

    // Embeds every collection image, turned each way in MATCH_ROTATIONS.
    private fun embedCollection(): List<Pair<Artwork, Embedding>> = artworks.flatMap { artwork ->
        val image = context.assets.open(artwork.assetPath).use(BitmapFactory::decodeStream)
        try {
            MATCH_ROTATIONS.mapNotNull { degrees ->
                val turned = rotate(image, degrees)
                try {
                    embed(turned)?.let { artwork to it }
                } finally {
                    if (turned !== image) turned.recycle()
                }
            }
        } finally {
            image.recycle()
        }
    }

    private fun embed(image: Bitmap): Embedding? {
        val embedder = embedder ?: createEmbedder().also { embedder = it }
        val argb = if (image.config == Bitmap.Config.ARGB_8888) {
            image
        } else {
            image.copy(Bitmap.Config.ARGB_8888, false)
        }
        try {
            return embedder.embed(BitmapImageBuilder(argb).build())
                .embeddingResult()
                .embeddings()
                .firstOrNull()
        } finally {
            if (argb !== image) argb.recycle()
        }
    }

    fun createEmbedder(): ImageEmbedder = ImageEmbedder.createFromOptions(
        context,
        ImageEmbedder.ImageEmbedderOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(IMAGE_EMBEDDER_MODEL).build())
            .setRunningMode(RunningMode.IMAGE)
            .setL2Normalize(true)
            .build(),
    )

    companion object {
        const val TAG = "ArtworkMatcher"

        /** Returns [image] turned clockwise by [degrees], or [image] itself for 0. */
        fun rotate(image: Bitmap, degrees: Float): Bitmap {
            if (degrees == 0f) return image
            val matrix = Matrix().apply { postRotate(degrees) }
            return Bitmap.createBitmap(image, 0, 0, image.width, image.height, matrix, true)
        }
    }
}
