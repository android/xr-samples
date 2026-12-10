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
package com.example.museumguide.ui.home

import android.graphics.Bitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.museumguide.data.FakeArtworkCropper
import com.example.museumguide.data.FakeArtworkMatcher
import com.example.museumguide.data.FakeGuideRepository
import com.example.museumguide.data.FakeQrCodeScanner
import com.example.museumguide.data.FakeTtsEngine
import com.example.museumguide.data.ModelStatus
import com.example.museumguide.data.MuseumCatalogDataSource
import com.example.museumguide.xr.data.FakeGlassesRepository
import com.example.museumguide.xr.data.MONA_LISA_INTRODUCTION
import com.example.museumguide.xr.data.XrTourRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

// Robolectric provides a real android.graphics.Bitmap implementation.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {
    val repository = FakeGuideRepository()
    val glassesRepository = FakeGlassesRepository()
    val qrCodeScanner = FakeQrCodeScanner()
    val monaLisa = MuseumCatalogDataSource.artworks.first { it.title == "Mona Lisa" }
    val image = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    val testDispatcher = UnconfinedTestDispatcher()
    val scope = CoroutineScope(SupervisorJob() + testDispatcher)
    lateinit var xrTourRepository: XrTourRepository
    lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        xrTourRepository = XrTourRepository(
            guideRepository = repository,
            glassesRepository = glassesRepository,
            artworkCropper = FakeArtworkCropper(),
            qrCodeScanner = qrCodeScanner,
            artworkMatcher = FakeArtworkMatcher(),
            guideVoice = FakeTtsEngine(),
            scope = scope,
            qrCodeDispatcher = testDispatcher,
        )
        viewModel = HomeViewModel(xrTourRepository)
    }

    @After
    fun tearDown() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    // Collects eagerly so WhileSubscribed upstreams are active and uiState.value stays current.
    fun TestScope.collectUiState(viewModel: HomeViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    // Takes a phone photo of the Mona Lisa poster, with its QR code in view.
    fun photographMonaLisaPoster() {
        qrCodeScanner.qrCode = monaLisa.qrCode
        viewModel.onPhotoCaptured(image)
    }

    @Test
    fun initialState_hasNoPhotoAndReflectsModelStatus() = runTest {
        collectUiState(viewModel)
        repository.modelStatus.value = ModelStatus.Downloading(42)

        val state = viewModel.uiState.value
        assertNull(state.capturedImage)
        assertEquals(ModelStatus.Downloading(42), state.modelStatus)
        assertFalse(state.canAskQuestion)
    }

    @Test
    fun identifiedPhoto_isShownWithItsConversation() = runTest {
        collectUiState(viewModel)

        photographMonaLisaPoster()

        val state = viewModel.uiState.value
        assertSame(image, state.capturedImage)
        assertEquals(listOf(MONA_LISA_INTRODUCTION), state.messages.map { it.text })
        assertSame(monaLisa, state.identifiedArtwork)
        assertTrue(state.canAskQuestion)
    }

    @Test
    fun identifiedPhoto_whenModelUnavailable_cantBeAskedAbout() = runTest {
        collectUiState(viewModel)
        repository.modelStatus.value = ModelStatus.Unavailable("Not supported")

        photographMonaLisaPoster()

        assertEquals(1, viewModel.uiState.value.messages.size)
        assertFalse(viewModel.uiState.value.canAskQuestion)
    }

    @Test
    fun toggleGuideMuted_isReflectedInUiState() = runTest {
        collectUiState(viewModel)

        viewModel.toggleGuideMuted()

        assertTrue(viewModel.uiState.value.isGuideMuted)
    }

    @Test
    fun replyError_isShownUntilDismissed() = runTest {
        collectUiState(viewModel)
        photographMonaLisaPoster()
        repository.responseStream = flow { throw IllegalStateException("Quota exceeded") }

        viewModel.askQuestion("Who painted it?")
        assertEquals("Quota exceeded", viewModel.uiState.value.errorMessage)

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun glassesConnection_isReflectedInUiState() = runTest {
        collectUiState(viewModel)
        assertFalse(viewModel.uiState.value.isGlassesConnected)

        glassesRepository.isConnected.value = true
        assertTrue(viewModel.uiState.value.isGlassesConnected)

        glassesRepository.isConnected.value = false
        assertFalse(viewModel.uiState.value.isGlassesConnected)
    }

    @Test
    fun retakePhoto_keepsGlassesConnection() = runTest {
        collectUiState(viewModel)
        glassesRepository.isConnected.value = true

        viewModel.retakePhoto()

        assertTrue(viewModel.uiState.value.isGlassesConnected)
    }

    @Test
    fun glassesTour_switchesToGlassesCameraOnlyWhileConnected() = runTest {
        collectUiState(viewModel)
        glassesRepository.isConnected.value = true
        assertFalse(viewModel.uiState.value.isUsingGlassesCamera)

        glassesRepository.isTourActive.value = true
        assertTrue(viewModel.uiState.value.isGlassesTourActive)
        assertTrue(viewModel.uiState.value.isUsingGlassesCamera)

        glassesRepository.isConnected.value = false
        assertFalse(viewModel.uiState.value.isUsingGlassesCamera)
    }

    @Test
    fun endGlassesTour_requestsTourEnd() = runTest {
        glassesRepository.isTourActive.value = true

        viewModel.endGlassesTour()

        assertTrue(glassesRepository.isEndTourRequested.value)
    }

    @Test
    fun glassesFrame_isShownInUiState() = runTest {
        collectUiState(viewModel)

        glassesRepository.glassesFrame.value = image

        assertSame(image, viewModel.uiState.value.glassesFrame)
    }

    @Test
    fun clearedViewModel_leavesTourAnsweringGlassesPhotos() = runTest {
        val store = ViewModelStore()
        val factory = viewModelFactory { initializer { HomeViewModel(xrTourRepository) } }
        ViewModelProvider(store, factory).get(HomeViewModel::class.java)
        store.clear()
        qrCodeScanner.qrCode = monaLisa.qrCode

        glassesRepository.photos.emit(image)

        assertEquals(
            listOf(MONA_LISA_INTRODUCTION),
            xrTourRepository.getConversationStream().value.messages.map { it.text },
        )
    }
}
