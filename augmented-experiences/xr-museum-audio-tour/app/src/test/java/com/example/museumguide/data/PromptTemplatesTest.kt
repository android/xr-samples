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
import androidx.test.core.app.ApplicationProvider
import com.example.museumguide.data.ChatMessage.Author
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric loads the prompt text from res/raw.
@RunWith(RobolectricTestRunner::class)
class PromptTemplatesTest {
    val artworks = MuseumCatalogDataSource.artworks
    val monaLisa = artworks.first { it.title == "Mona Lisa" }
    val promptTemplates =
        PromptTemplates.fromResources(
            ApplicationProvider.getApplicationContext<Context>().resources,
        )

    @Test
    fun answerQuestion_includesCollectionTranscriptAndQuestion() {
        val history =
            listOf(
                ChatMessage(0, Author.Guide, "This is Mona Lisa by Leonardo da Vinci."),
                ChatMessage(1, Author.Visitor, "Who made it?"),
            )

        val prompt = promptTemplates.answerQuestion(history, "What color is it?", monaLisa)

        assertTrue(prompt.contains("Mona Lisa, Leonardo da Vinci ("))
        assertTrue(
            prompt.contains(
                "Guide: This is Mona Lisa by Leonardo da Vinci.\nVisitor: Who made it?",
            ),
        )
        assertTrue(prompt.contains("<question>\nWhat color is it?\n</question>"))
        assertFalse(prompt.lines().any { it.startsWith(" ") })
    }

    @Test
    fun answerQuestion_keepsOnlyRecentHistory() {
        val history = (0 until 10).map { ChatMessage(it.toLong(), Author.Guide, "message $it") }

        val prompt = promptTemplates.answerQuestion(history, "Tell me more", monaLisa)

        assertFalse(prompt.contains("message 3"))
        assertTrue(prompt.contains("message 4"))
        assertTrue(prompt.contains("message 9"))
    }

    @Test
    fun answerQuestion_withPercentInQuestion_isPreservedVerbatim() {
        val prompt = promptTemplates.answerQuestion(emptyList(), "Is it 100% gold?", monaLisa)

        assertTrue(prompt.contains("<question>\nIs it 100% gold?\n</question>"))
    }

    @Test
    fun answerQuestion_includesArtworkDetailsAndShortCollectionList() {
        val prompt = promptTemplates.answerQuestion(emptyList(), "Who painted it?", monaLisa)

        assertTrue(prompt.contains("Title: Mona Lisa"))
        assertTrue(prompt.contains("About the artist: ${monaLisa.artistBio}"))
        artworks.forEach { artwork ->
            assertTrue(artwork.title, prompt.contains("${artwork.title}, ${artwork.artist} ("))
            assertTrue(artwork.title, prompt.contains(artwork.subjectCategory))
            assertFalse(artwork.title, prompt.contains(artwork.visualDescriptors))
        }
    }
}
