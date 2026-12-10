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
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ChatMessage.Author
import com.example.museumguide.data.FakeArtworkCropper
import com.example.museumguide.data.FakeArtworkMatcher
import com.example.museumguide.data.FakeGuideRepository
import com.example.museumguide.data.FakeQrCodeScanner
import com.example.museumguide.data.FakeTtsEngine
import com.example.museumguide.data.GuideRepository
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.data.MuseumCatalogDataSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

const val MONA_LISA_INTRODUCTION = "This is Mona Lisa by Leonardo da Vinci."

// Robolectric provides a real android.graphics.Bitmap implementation.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class XrTourRepositoryTest {
    val repository = FakeGuideRepository()
    val glassesRepository = FakeGlassesRepository()
    val artworkCropper = FakeArtworkCropper()
    val guideVoice = FakeTtsEngine()
    val qrCodeScanner = FakeQrCodeScanner()
    val artworkMatcher = FakeArtworkMatcher()
    val monaLisa = MuseumCatalogDataSource.artworks.first { it.title == "Mona Lisa" }
    val image = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    val testDispatcher = UnconfinedTestDispatcher()
    val scope = CoroutineScope(SupervisorJob() + testDispatcher)
    lateinit var xrTourRepository: XrTourRepository

    @Before
    fun setUp() {
        // runTest shares this dispatcher's scheduler, so the tour's coroutines run eagerly.
        Dispatchers.setMain(testDispatcher)
        xrTourRepository = createXrTourRepository()
    }

    @After
    fun tearDown() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    fun createXrTourRepository(guideRepository: GuideRepository = repository) = XrTourRepository(
        guideRepository = guideRepository,
        glassesRepository = glassesRepository,
        artworkCropper = artworkCropper,
        qrCodeScanner = qrCodeScanner,
        artworkMatcher = artworkMatcher,
        guideVoice = guideVoice,
        scope = scope,
        qrCodeDispatcher = testDispatcher,
    )

    val conversation: TourConversation
        get() = xrTourRepository.getConversationStream().value

    // Takes a phone photo of the Mona Lisa poster, with its QR code in view.
    fun photographMonaLisaPoster() {
        qrCodeScanner.qrCode = monaLisa.qrCode
        xrTourRepository.onPhotoCaptured(image)
    }

    @Test
    fun askQuestion_streamsAnswerIntoGuideMessage() = runTest {
        photographMonaLisaPoster()
        val chunks = MutableSharedFlow<String>()
        repository.responseStream = chunks

        xrTourRepository.askQuestion("Who painted it?")
        assertTrue(conversation.isGenerating)
        chunks.emit("Leonardo ")
        chunks.emit("da Vinci.")

        val state = conversation
        assertSame(image, state.capturedImage)
        assertEquals(ChatMessage(2, Author.Guide, "Leonardo da Vinci."), state.messages.last())
    }

    @Test
    fun askQuestion_sendsHistoryAndAppendsAnswer() = runTest {
        photographMonaLisaPoster()

        repository.responseStream = flow { emit("It is brown and green.") }
        xrTourRepository.askQuestion("  What color is it?  ")

        val state = conversation
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION, "What color is it?", "It is brown and green."),
            state.messages.map { it.text },
        )
        assertEquals(
            listOf(Author.Guide, Author.Visitor, Author.Guide),
            state.messages.map { it.author },
        )
        val (history, question) = repository.askedQuestions.single()
        assertEquals("What color is it?", question)
        assertEquals(listOf(MONA_LISA_INTRODUCTION), history.map { it.text })
        assertFalse(state.isGenerating)
    }

    @Test
    fun guideReplies_areSpokenTrimmed() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = flow { emit(" Leonardo da Vinci. ") }

        xrTourRepository.askQuestion("Who painted it?")

        assertEquals(listOf(MONA_LISA_INTRODUCTION, "Leonardo da Vinci."), guideVoice.spokenTexts)
        assertFalse(glassesRepository.isGuideSpeaking.value)
    }

    @Test
    fun replySkippedOnGlasses_isNotSpoken() = runTest {
        glassesRepository.isReplySkipped.value = true

        photographMonaLisaPoster()

        assertTrue(guideVoice.spokenTexts.isEmpty())
        assertEquals(listOf<String?>(MONA_LISA_INTRODUCTION), glassesRepository.announcements)
    }

    @Test
    fun mutedGuide_isSilent_andStaysMutedForNewPhotos() = runTest {
        xrTourRepository.toggleGuideMuted()
        xrTourRepository.retakePhoto()

        photographMonaLisaPoster()

        assertTrue(conversation.isGuideMuted)
        assertTrue(guideVoice.spokenTexts.isEmpty())
    }

    @Test
    fun muting_stopsSpeech() = runTest {
        val stopsBefore = guideVoice.stopCount

        xrTourRepository.toggleGuideMuted()

        assertTrue(guideVoice.stopCount > stopsBefore)
    }

    @Test
    fun startingGlassesTour_unmutesGuide() = runTest {
        xrTourRepository.toggleGuideMuted()

        glassesRepository.isTourActive.value = true

        assertFalse(conversation.isGuideMuted)
    }

    @Test
    fun duringGlassesTour_guideCantBeMutedAndKeepsSpeaking() = runTest {
        glassesRepository.isTourActive.value = true

        xrTourRepository.toggleGuideMuted()
        photographMonaLisaPoster()

        assertFalse(conversation.isGuideMuted)
        assertEquals(listOf(MONA_LISA_INTRODUCTION), guideVoice.spokenTexts)
    }

    @Test
    fun stopRequestFromGlasses_stopsSpeech() = runTest {
        val stopsBefore = guideVoice.stopCount

        glassesRepository.stopSpeakingRequests.emit(Unit)

        assertTrue(guideVoice.stopCount > stopsBefore)
    }

    @Test
    fun endingGlassesTour_stopsSpeechAndCancelsReply() = runTest {
        glassesRepository.isTourActive.value = true
        photographMonaLisaPoster()
        // Never emits, so the reply is still being generated when the tour ends.
        repository.responseStream = MutableSharedFlow()
        xrTourRepository.askQuestion("Who painted it?")
        assertTrue(conversation.isGenerating)
        val stopsBefore = guideVoice.stopCount

        glassesRepository.isTourActive.value = false

        assertTrue(guideVoice.stopCount > stopsBefore)
        assertFalse(conversation.isGenerating)
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION, "Who painted it?"),
            conversation.messages.map { it.text },
        )
    }

    @Test
    fun askQuestion_withoutPhotoOrBlankText_isIgnored() = runTest {
        xrTourRepository.askQuestion("What is it?")
        assertTrue(repository.askedQuestions.isEmpty())

        photographMonaLisaPoster()
        xrTourRepository.askQuestion("   ")

        assertTrue(repository.askedQuestions.isEmpty())
    }

    @Test
    fun askQuestion_whileGenerating_isIgnored() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = MutableSharedFlow() // Never completes.
        xrTourRepository.askQuestion("Who painted it?")

        xrTourRepository.askQuestion("What color is it?")

        assertEquals("Who painted it?", repository.askedQuestions.single().second)
        assertTrue(conversation.isGenerating)
    }

    @Test
    fun generationError_removesEmptyReplyAndShowsError() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = flow { throw IllegalStateException("Quota exceeded") }

        xrTourRepository.askQuestion("Who painted it?")

        val state = conversation
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION, "Who painted it?"),
            state.messages.map { it.text },
        )
        assertEquals("Quota exceeded", state.errorMessage)
        assertFalse(state.isGenerating)

        xrTourRepository.dismissError()
        assertNull(conversation.errorMessage)
    }

    @Test
    fun modelStatusError_isReportedAsUnavailable() = runTest {
        val failingRepository =
            object : GuideRepository by repository {
                override fun getModelStatusStream() =
                    flow<ModelStatus> { throw RuntimeException("boom") }
            }
        val failingTour = createXrTourRepository(guideRepository = failingRepository)

        assertEquals(ModelStatus.Unavailable("boom"), failingTour.getModelStatusStream().value)
    }

    @Test
    fun askQuestion_whileModelDownloading_waitsThenAnswers() = runTest {
        repository.modelStatus.value = ModelStatus.Downloading()
        photographMonaLisaPoster()
        repository.responseStream = flow { emit("Leonardo da Vinci.") }

        xrTourRepository.askQuestion("Who painted it?")
        assertTrue(repository.askedQuestions.isEmpty())
        assertTrue(conversation.isGenerating)

        repository.modelStatus.value = ModelStatus.Available

        assertEquals("Leonardo da Vinci.", conversation.messages.last().text)
        assertFalse(conversation.isGenerating)
    }

    @Test
    fun askQuestion_whenModelUnavailable_showsReasonWithoutGenerating() = runTest {
        repository.modelStatus.value = ModelStatus.Unavailable("Not supported")
        photographMonaLisaPoster()

        xrTourRepository.askQuestion("Who painted it?")

        val state = conversation
        assertTrue(repository.askedQuestions.isEmpty())
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION, "Who painted it?"),
            state.messages.map { it.text },
        )
        assertEquals("Not supported", state.errorMessage)
        assertFalse(state.isGenerating)
    }

    @Test
    fun retakePhoto_clearsPhotoAndConversation() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = MutableSharedFlow() // Still generating when retaking.
        xrTourRepository.askQuestion("Who painted it?")

        xrTourRepository.retakePhoto()

        val state = conversation
        assertNull(state.capturedImage)
        assertNull(state.identifiedArtwork)
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isGenerating)
    }

    @Test
    fun canceledReply_finishingLate_doesNotEndNewerReply() = runTest {
        photographMonaLisaPoster()
        // The first reply's stream holds up its cancellation until the test releases it.
        val releaseCanceledReply = CompletableDeferred<Unit>()
        repository.responseStream = flow {
            try {
                awaitCancellation()
            } finally {
                withContext(NonCancellable) { releaseCanceledReply.await() }
            }
        }
        xrTourRepository.askQuestion("Who painted it?")
        xrTourRepository.retakePhoto()

        photographMonaLisaPoster()
        repository.responseStream = MutableSharedFlow() // Still generating.
        xrTourRepository.askQuestion("When was it painted?")
        releaseCanceledReply.complete(Unit)

        assertTrue(conversation.isGenerating)
    }

    @Test
    fun completedReplies_areAnnouncedForGlasses() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = flow {
            emit(" Leonardo ")
            emit("da Vinci. ")
        }

        xrTourRepository.askQuestion("Who painted it?")

        assertEquals(
            listOf<String?>(MONA_LISA_INTRODUCTION, "Leonardo da Vinci."),
            glassesRepository.announcements,
        )
    }

    @Test
    fun failedReply_isAnnouncedAsFailureForGlasses() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = flow { throw IllegalStateException("boom") }

        xrTourRepository.askQuestion("Who painted it?")

        assertEquals(listOf(MONA_LISA_INTRODUCTION, null), glassesRepository.announcements)
    }

    @Test
    fun glassesTouchpadPhoto_startsConversation() = runTest {
        qrCodeScanner.qrCode = monaLisa.qrCode

        glassesRepository.photos.emit(image)

        assertSame(image, conversation.capturedImage)
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION),
            conversation.messages.map { it.text },
        )
    }

    @Test
    fun glassesTouchpadPhoto_isShownCroppedToArtwork() = runTest {
        val cropped = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        artworkCropper.croppedPhoto = cropped

        glassesRepository.photos.emit(image)

        assertEquals(listOf(image), artworkCropper.photosToCrop)
        assertSame(cropped, conversation.capturedImage)
    }

    @Test
    fun phonePhoto_isNotCropped() = runTest {

        xrTourRepository.onPhotoCaptured(image)

        assertTrue(artworkCropper.photosToCrop.isEmpty())
        assertSame(image, conversation.capturedImage)
    }

    @Test
    fun glassesFollowUpQuestion_isAskedAboutCurrentPhoto() = runTest {
        qrCodeScanner.qrCode = monaLisa.qrCode
        glassesRepository.photos.emit(image)
        repository.responseStream = flow { emit("Leonardo da Vinci.") }

        glassesRepository.followUpQuestions.emit("Who is the painter?")

        assertEquals("Who is the painter?", repository.askedQuestions.last().second)
        assertEquals(
            listOf(MONA_LISA_INTRODUCTION, "Who is the painter?", "Leonardo da Vinci."),
            conversation.messages.map { it.text },
        )
    }

    @Test
    fun photoWithPosterQrCode_namesArtworkAndArtist() = runTest {

        photographMonaLisaPoster()

        val state = conversation
        assertEquals(listOf(MONA_LISA_INTRODUCTION), state.messages.map { it.text })
        assertEquals(listOf(MONA_LISA_INTRODUCTION), guideVoice.spokenTexts)
        assertSame(monaLisa, state.identifiedArtwork)
    }

    @Test
    fun photoWithPosterQrCode_whenModelUnavailable_stillNamesArtwork() = runTest {
        repository.modelStatus.value = ModelStatus.Unavailable("Not supported")

        photographMonaLisaPoster()

        val state = conversation
        assertEquals(1, state.messages.size)
        assertNull(state.errorMessage)
    }

    @Test
    fun photoWithoutQrCodeOrImageMatch_guideAsksForAnotherPhoto() = runTest {

        xrTourRepository.onPhotoCaptured(image)

        val state = conversation
        assertSame(image, state.capturedImage)
        assertEquals(listOf(NO_MATCH_REPLY), state.messages.map { it.text })
        assertEquals(listOf(NO_MATCH_REPLY), guideVoice.spokenTexts)
        assertEquals(listOf<String?>(NO_MATCH_REPLY), glassesRepository.announcements)
        assertNull(state.identifiedArtwork)
        assertNull(state.errorMessage)
        assertFalse(state.isGenerating)
        assertTrue(repository.askedQuestions.isEmpty())
    }

    @Test
    fun photoWithoutQrCode_whileModelDownloading_repliesWithoutWaiting() = runTest {
        repository.modelStatus.value = ModelStatus.Downloading()

        xrTourRepository.onPhotoCaptured(image)

        val state = conversation
        assertEquals(listOf(NO_MATCH_REPLY), state.messages.map { it.text })
        assertFalse(state.isGenerating)
    }

    @Test
    fun photoWithUnknownQrCode_guideAsksForAnotherPhoto() = runTest {
        qrCodeScanner.qrCode = "https://example.com"

        xrTourRepository.onPhotoCaptured(image)

        val state = conversation
        assertEquals(listOf(NO_MATCH_REPLY), state.messages.map { it.text })
        assertNull(state.identifiedArtwork)
    }

    @Test
    fun newPhotoWithoutQrCode_clearsPreviouslyIdentifiedArtwork() = runTest {
        photographMonaLisaPoster()
        qrCodeScanner.qrCode = null

        xrTourRepository.onPhotoCaptured(image)

        assertNull(conversation.identifiedArtwork)
    }

    @Test
    fun glassesFollowUpQuestion_withoutIdentifiedArtwork_guideAsksForAnotherPhoto() = runTest {
        glassesRepository.isTourActive.value = true
        glassesRepository.photos.emit(image)
        repository.responseStream = flow { emit("Leonardo da Vinci.") }

        glassesRepository.followUpQuestions.emit("Who painted it?")

        assertTrue(repository.askedQuestions.isEmpty())
        assertEquals(
            listOf(NO_MATCH_REPLY, "Who painted it?", NO_MATCH_REPLY),
            conversation.messages.map { it.text },
        )
        assertEquals(
            listOf<String?>(NO_MATCH_REPLY, NO_MATCH_REPLY),
            glassesRepository.announcements,
        )
        assertEquals(listOf(NO_MATCH_REPLY, NO_MATCH_REPLY), guideVoice.spokenTexts)
        assertFalse(conversation.isGenerating)
    }

    @Test
    fun init_preparesTheArtworkMatcher() {
        assertTrue(artworkMatcher.isPrepared)
    }

    @Test
    fun photoWithoutQrCode_matchingCollectionImage_namesArtwork() = runTest {
        artworkMatcher.artwork = monaLisa

        xrTourRepository.onPhotoCaptured(image)

        val state = conversation
        assertEquals(listOf(MONA_LISA_INTRODUCTION), state.messages.map { it.text })
        assertSame(image, artworkMatcher.photos.single())
        assertTrue(repository.askedQuestions.isEmpty())
        assertSame(monaLisa, state.identifiedArtwork)
    }

    @Test
    fun photoWithPosterQrCode_isNotComparedWithCollectionImages() = runTest {
        qrCodeScanner.qrCode = monaLisa.qrCode

        xrTourRepository.onPhotoCaptured(image)

        assertTrue(artworkMatcher.photos.isEmpty())
    }

    @Test
    fun glassesPhotoWithoutQrCode_comparesTheCroppedPhoto() = runTest {
        val cropped = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        artworkCropper.croppedPhoto = cropped

        glassesRepository.photos.emit(image)

        assertSame(cropped, artworkMatcher.photos.single())
    }

    @Test
    fun glassesPhoto_isScannedForQrCodeBeforeCropping() = runTest {
        artworkCropper.croppedPhoto = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)

        glassesRepository.photos.emit(image)

        assertSame(image, qrCodeScanner.scannedPhotos.first())
    }

    @Test
    fun glassesPhotoWithoutQrCode_scansTheFramesBeforeTheTap() = runTest {
        val frameBeforeTap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        glassesRepository.framesBeforePhoto += listOf(image, frameBeforeTap)
        qrCodeScanner.qrCodesByPhoto[frameBeforeTap] = monaLisa.qrCode

        glassesRepository.photos.emit(image)

        assertSame(frameBeforeTap, qrCodeScanner.scannedPhotos.last())
        assertSame(monaLisa, conversation.identifiedArtwork)
    }

    @Test
    fun askQuestion_afterQrCode_asksAboutThatArtwork() = runTest {
        photographMonaLisaPoster()
        repository.responseStream = flow { emit("Leonardo da Vinci.") }

        xrTourRepository.askQuestion("Who painted it?")

        assertEquals(listOf<Any?>(monaLisa), repository.questionArtworks)
    }

    @Test
    fun close_stopsHandlingGlassesPhotosAndReleasesModels() = runTest {
        xrTourRepository.close()

        glassesRepository.photos.emit(image)

        assertNull(conversation.capturedImage)
        assertTrue(repository.isClosed)
        assertTrue(artworkCropper.isClosed)
        assertTrue(guideVoice.isClosed)
    }
}
