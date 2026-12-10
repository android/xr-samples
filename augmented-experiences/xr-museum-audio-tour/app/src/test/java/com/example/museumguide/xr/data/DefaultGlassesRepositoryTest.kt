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
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric provides a real android.graphics.Bitmap implementation.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DefaultGlassesRepositoryTest {
    val repository =
        DefaultGlassesRepository(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() {
        repository.onTourEnded()
        repository.onPhotoChanged(hasPhoto = false)
    }

    @Test
    fun onPhotoChanged_updatesHasPhotoStream() {
        repository.onPhotoChanged(hasPhoto = true)
        assertTrue(repository.getHasPhotoStream().value)

        repository.onPhotoChanged(hasPhoto = false)
        assertFalse(repository.getHasPhotoStream().value)
    }

    @Test
    fun onTourStarted_marksTourActive() = runTest {
        repository.onTourStarted()

        assertTrue(repository.getTourActiveStream().first())
        assertFalse(repository.getEndTourRequestedStream().first())
    }

    @Test
    fun requestEndTour_whileActive_requestsEnd() = runTest {
        repository.onTourStarted()

        repository.requestEndTour()

        assertTrue(repository.getEndTourRequestedStream().first())
    }

    @Test
    fun requestEndTour_whileInactive_isIgnored() = runTest {
        repository.requestEndTour()

        assertFalse(repository.getEndTourRequestedStream().first())
    }

    @Test
    fun onTourEnded_clearsActiveAndEndRequest() = runTest {
        repository.onTourStarted()
        repository.requestEndTour()

        repository.onTourEnded()

        assertFalse(repository.getTourActiveStream().first())
        assertFalse(repository.getEndTourRequestedStream().first())
    }

    @Test
    fun announce_whileActive_isDelivered() = runTest {
        repository.onTourStarted()
        val received = mutableListOf<String?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.getAnnouncementStream().toList(received)
        }

        repository.announce("The Starry Night.")
        repository.announce(null)

        assertEquals(listOf("The Starry Night.", null), received)
        job.cancel()
    }

    @Test
    fun announce_whileInactive_isDropped() = runTest {
        val received = mutableListOf<String?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.getAnnouncementStream().toList(received)
        }

        repository.announce("The Starry Night.")

        assertTrue(received.isEmpty())
        job.cancel()
    }

    @Test
    fun takePhoto_sendsNextGlassesFrameAfterTap() = runTest {
        repository.onTourStarted()
        val olderFrame = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val nextFrame = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val received = mutableListOf<Bitmap>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.getPhotoStream().toList(received)
        }
        repository.onGlassesFrame(olderFrame)

        assertTrue(repository.takePhoto())
        assertTrue(received.isEmpty())

        repository.onGlassesFrame(nextFrame)
        repository.onGlassesFrame(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))

        assertEquals(listOf(nextFrame), received)
        job.cancel()
    }

    @Test
    fun onTourEnded_dropsPendingPhotoRequest() = runTest {
        repository.onTourStarted()
        repository.onGlassesFrame(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))
        repository.takePhoto()
        val received = mutableListOf<Bitmap>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.getPhotoStream().toList(received)
        }

        repository.onTourEnded()
        repository.onTourStarted()
        repository.onGlassesFrame(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))

        assertTrue(received.isEmpty())
        job.cancel()
    }

    @Test
    fun takePhoto_beforeFirstFrame_returnsFalse() = runTest {
        repository.onTourStarted()

        assertFalse(repository.takePhoto())
    }

    @Test
    fun onTourEnded_clearsGlassesFrame() = runTest {
        repository.onTourStarted()
        repository.onGlassesFrame(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))

        repository.onTourEnded()

        assertNull(repository.getGlassesFrameStream().value)
    }

    @Test
    fun onTourStarted_clearsStaleEndRequest() = runTest {
        repository.onTourStarted()
        repository.requestEndTour()

        repository.onTourStarted()

        assertFalse(repository.getEndTourRequestedStream().first())
    }
}
