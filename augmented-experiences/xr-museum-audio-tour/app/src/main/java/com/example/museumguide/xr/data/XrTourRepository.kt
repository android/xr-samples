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

import android.graphics.Bitmap
import android.util.Log
import com.example.museumguide.data.Artwork
import com.example.museumguide.data.ArtworkCropper
import com.example.museumguide.data.ArtworkMatcher
import com.example.museumguide.data.ArtworkRepository
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ChatMessage.Author
import com.example.museumguide.data.DefaultArtworkRepository
import com.example.museumguide.data.GuideRepository
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.data.QrCodeScanner
import com.example.museumguide.data.TtsEngine
import com.example.museumguide.data.scanPrimaryQrCodeWithZoom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// How the guide introduces the artwork it finds. The catalog is in English, so this is too.
const val INTRODUCTION_FORMAT = "This is %s by %s."

// What the guide says when neither the poster's QR code nor its image identifies the artwork.
const val NO_MATCH_REPLY =
    "I can't tell which piece of art this is. Try a closer photo with the poster's QR code in " +
        "view."

/** The photo being discussed and the conversation about it, shown on the phone. */
data class TourConversation(
    val capturedImage: Bitmap? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val isGuideMuted: Boolean = false,
    /** The artwork in the photo, from its poster's QR code or image, or `null` if unknown. */
    val identifiedArtwork: Artwork? = null,
)

/**
 * Runs the audio tour for the phone and the glasses: identifies the artwork in each photo, streams
 * the guide's replies, and speaks them. Photos, follow-up questions, and stop requests from the
 * glasses are handled for as long as [scope] is active.
 */
class XrTourRepository(
    val guideRepository: GuideRepository,
    val glassesRepository: GlassesRepository,
    val artworkCropper: ArtworkCropper,
    val qrCodeScanner: QrCodeScanner,
    // Compares photos with the collection's images when there's no QR code to read.
    val artworkMatcher: ArtworkMatcher,
    // Speaks the guide's replies, on the phone or, during the tour, on the glasses.
    val guideVoice: TtsEngine,
    val scope: CoroutineScope,
    val artworkRepository: ArtworkRepository = DefaultArtworkRepository(),
    // Where photos are cropped to look for QR codes; tests run it on the test thread.
    val qrCodeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : AutoCloseable {

    private val conversation = MutableStateFlow(TourConversation())
    private var generationJob: Job? = null
    private var speechJob: Job? = null
    private var speechId = 0
    private var nextMessageId = 0L
    private var activeReplyId = -1L

    // Kept current while the scope is active; the guide always speaks during the glasses tour.
    private val isGlassesTourActive: StateFlow<Boolean> =
        glassesRepository.getTourActiveStream().stateIn(scope, SharingStarted.Eagerly, false)

    // Started once and kept while the scope is active, so the status check and download don't
    // restart every time the app comes back from the background.
    private val modelStatus: StateFlow<ModelStatus> =
        guideRepository
            .getModelStatusStream()
            .catch { error ->
                emit(ModelStatus.Unavailable(error.message ?: "Gemini Nano is unavailable."))
            }
            .stateIn(scope, SharingStarted.Eagerly, ModelStatus.Checking)

    init {
        // Prepares the collection's images for matching now, so the first photo doesn't wait.
        scope.launch {
            try {
                artworkMatcher.prepare()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // It tries again on the first photo.
                Log.w(TAG, "Couldn't prepare the collection's images for matching", e)
            }
        }
        // Glasses photos are handled even while the phone is locked. The photo shown is cropped to
        // the artwork, but the QR code below it is looked for in the full photo.
        scope.launch {
            glassesRepository.getPhotoStream().collect { photo ->
                // Tapping the glasses can shake them and blur the photo, so the frames just
                // before the tap are scanned for the QR code too.
                val qrCodePhotos = (listOf(photo) + glassesRepository.getRecentFrames()).distinct()
                identifyPhoto(image = artworkCropper.cropPhoto(photo), qrCodePhotos = qrCodePhotos)
            }
        }
        // Follow-up questions asked with a forward swipe on the glasses.
        scope.launch {
            glassesRepository.getFollowUpQuestionStream().collect(::askQuestion)
        }
        // The glasses tour is audio only, so starting it always unmutes the guide. Ending it stops
        // the reply, so the phone doesn't keep talking after the visitor leaves the tour.
        scope.launch {
            glassesRepository.getTourActiveStream().collect { isTourActive ->
                if (isTourActive) {
                    conversation.update { it.copy(isGuideMuted = false) }
                } else {
                    cancelReply()
                }
            }
        }
        // A tap on the glasses stops the reply being spoken.
        scope.launch {
            glassesRepository.getStopSpeakingRequestStream().collect { stopSpeaking() }
        }
    }

    fun getConversationStream(): StateFlow<TourConversation> = conversation.asStateFlow()

    fun getModelStatusStream(): StateFlow<ModelStatus> = modelStatus

    /** Stores the new phone photo and has the guide introduce the artwork in it. */
    fun onPhotoCaptured(image: Bitmap) = identifyPhoto(image, qrCodePhotos = listOf(image))

    /**
     * Shows [image] and names its artwork, found from a poster QR code in [qrCodePhotos] or by
     * matching [image] with the collection's images. If neither works, the guide asks for another
     * photo.
     */
    private fun identifyPhoto(image: Bitmap, qrCodePhotos: List<Bitmap>) {
        generationJob?.cancel()
        conversation.value =
            TourConversation(capturedImage = image, isGuideMuted = conversation.value.isGuideMuted)
        glassesRepository.onPhotoChanged(hasPhoto = true)
        // Doesn't use Gemini Nano, so this works even while it's downloading or if it's
        // unavailable.
        streamGuideReply {
            val artwork = findArtworkByQrCode(qrCodePhotos) ?: findArtworkByImage(image)
            if (artwork == null) {
                Log.i(TAG, "No QR code or image match")
                flowOf(NO_MATCH_REPLY)
            } else {
                conversation.update { it.copy(identifiedArtwork = artwork) }
                flowOf(INTRODUCTION_FORMAT.format(artwork.title, artwork.artist))
            }
        }
    }

    /** Returns the collection artwork whose image matches [photo], or `null` if none does. */
    private suspend fun findArtworkByImage(photo: Bitmap): Artwork? = try {
        artworkMatcher.findArtwork(photo)?.also { Log.i(TAG, "Identified by image: ${it.title}") }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Treated as no match, so the guide asks for another photo.
        Log.w(TAG, "Couldn't compare the photo with the collection's images", e)
        null
    }

    /** Returns the artwork for the first poster QR code read in [photos], scanned in order. */
    private suspend fun findArtworkByQrCode(photos: List<Bitmap>): Artwork? {
        for (photo in photos) {
            findArtworkByQrCode(photo)?.let { artwork ->
                Log.i(TAG, "Identified by QR code: ${artwork.qrCode}")
                return artwork
            }
        }
        return null
    }

    /** Returns the artwork for the poster QR code in [photo], or `null` if none is read. */
    private suspend fun findArtworkByQrCode(photo: Bitmap): Artwork? = try {
        qrCodeScanner.scanPrimaryQrCodeWithZoom(photo, qrCodeDispatcher)
            ?.let(artworkRepository::getArtworkByQrCode)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // The photo can still be matched by its image.
        Log.w(TAG, "Couldn't scan the photo for a QR code", e)
        null
    }

    /** Waits while Gemini Nano is checked or downloaded; throws with the reason if unavailable. */
    private suspend fun awaitAvailableModel() {
        val status =
            modelStatus.first { it == ModelStatus.Available || it is ModelStatus.Unavailable }
        if (status is ModelStatus.Unavailable) throw IllegalStateException(status.reason)
    }

    /** Sends a follow-up [question] about the current photo or the collection. */
    fun askQuestion(question: String) {
        val image = conversation.value.capturedImage ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty() || conversation.value.isGenerating) return

        val history = conversation.value.messages
        conversation.update {
            it.copy(messages = it.messages + newMessage(Author.Visitor, trimmed))
        }
        val artwork = conversation.value.identifiedArtwork
        streamGuideReply {
            if (artwork == null) {
                // It isn't known which artwork the question is about. The reply is still
                // announced, so the glasses stop waiting for one.
                flowOf(NO_MATCH_REPLY)
            } else {
                awaitAvailableModel()
                guideRepository.getAnswerStream(image, history, trimmed, artwork)
            }
        }
    }

    /** Clears the current photo and conversation so another photo can be taken. */
    fun retakePhoto() {
        generationJob?.cancel()
        stopSpeaking()
        conversation.value = TourConversation(isGuideMuted = conversation.value.isGuideMuted)
        glassesRepository.onPhotoChanged(hasPhoto = false)
    }

    /** Mutes or unmutes the guide's spoken replies; muting also stops any reply playing. */
    fun toggleGuideMuted() {
        // The glasses tour is audio only, so the guide can't be muted during it.
        if (isGlassesTourActive.value) return
        conversation.update { it.copy(isGuideMuted = !it.isGuideMuted) }
        if (conversation.value.isGuideMuted) stopSpeaking()
    }

    fun dismissError() = conversation.update { it.copy(errorMessage = null) }

    // Appends an empty guide message and fills it in as response chunks stream in.
    private fun streamGuideReply(responseStream: suspend () -> Flow<String>) {
        // A new reply replaces the one being spoken.
        stopSpeaking()
        val reply = newMessage(Author.Guide, "")
        conversation.update {
            it.copy(messages = it.messages + reply, isGenerating = true, errorMessage = null)
        }
        activeReplyId = reply.id
        generationJob =
            scope.launch {
                try {
                    var receivedText = false
                    responseStream().collect { chunk ->
                        receivedText = receivedText || chunk.isNotBlank()
                        appendToMessage(reply.id, chunk)
                    }
                    // Gemini Nano can finish without any text (for example, when a safety check
                    // blocks the reply); report it instead of leaving an empty "thinking" bubble.
                    check(receivedText) { "Gemini Nano didn't return an answer. Please try again." }
                    // The glasses speak a fallback if the reply is empty.
                    val replyText =
                        conversation.value.messages.firstOrNull { it.id == reply.id }?.text?.trim()
                    glassesRepository.announce(replyText)
                    // Checked here, before speaking, so a reply the visitor skipped on the glasses
                    // never starts playing.
                    if (!glassesRepository.getSkipReplyStream().value) replyText?.let(::speak)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    glassesRepository.announce(null)
                    conversation.update {
                        it.copy(
                            messages =
                                it.messages.filterNot { message ->
                                    message.id == reply.id && message.text.isEmpty()
                                },
                            errorMessage = e.message
                                ?: "Gemini Nano couldn't answer. Please try again.",
                        )
                    }
                } finally {
                    // A canceled job can finish after a newer reply starts; don't clear its flag.
                    if (activeReplyId == reply.id) {
                        conversation.update { it.copy(isGenerating = false) }
                    }
                }
            }
    }

    private fun appendToMessage(messageId: Long, chunk: String) = conversation.update { state ->
        state.copy(
            messages =
                state.messages.map { message ->
                    if (message.id == messageId) {
                        message.copy(text = message.text + chunk)
                    } else {
                        message
                    }
                },
        )
    }

    // Speaks [text] unless the guide is muted, and tells the glasses while it's speaking.
    private fun speak(text: String) {
        if (conversation.value.isGuideMuted && !isGlassesTourActive.value) return
        // Identifies this reply, so a canceled one finishing late doesn't clear a newer one's flag.
        val id = ++speechId
        glassesRepository.onGuideSpeakingChanged(true)
        speechJob =
            scope.launch {
                try {
                    guideVoice.speak(text)
                } finally {
                    if (id == speechId) glassesRepository.onGuideSpeakingChanged(false)
                }
            }
    }

    private fun stopSpeaking() {
        speechId++
        speechJob?.cancel()
        speechJob = null
        guideVoice.stop()
        glassesRepository.onGuideSpeakingChanged(false)
    }

    // Stops the reply being generated or spoken, and drops its message if nothing arrived yet.
    private fun cancelReply() {
        generationJob?.cancel()
        stopSpeaking()
        conversation.update { state ->
            state.copy(
                messages =
                    state.messages.filterNot { it.id == activeReplyId && it.text.isEmpty() },
                isGenerating = false,
            )
        }
    }

    private fun newMessage(author: Author, text: String) =
        ChatMessage(nextMessageId++, author, text)

    /** Stops the tour's work and releases the on-device models and the voice. */
    override fun close() {
        scope.cancel()
        guideRepository.close()
        artworkCropper.close()
        qrCodeScanner.close()
        artworkMatcher.close()
        guideVoice.close()
    }

    companion object {
        const val TAG = "XrTourRepository"
    }
}
