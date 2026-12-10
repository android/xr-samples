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

import android.content.res.Resources
import androidx.annotation.RawRes
import com.example.museumguide.R

/**
 * Builds the prompts sent to Gemini Nano.
 *
 * The prompt text lives in `res/raw/prompt_*.txt` so it can be versioned and tuned separately from
 * this code, which only fills in the `{{placeholder}}` values.
 */
class PromptTemplates(
    val answerQuestionTemplate: String,
    val artworkSectionTemplate: String,
) {
    fun answerQuestion(
        history: List<ChatMessage>,
        question: String,
        artwork: Artwork,
        artworks: List<Artwork> = MuseumCatalogDataSource.artworks,
    ): String {
        val transcript =
            history.takeLast(MAX_HISTORY_MESSAGES).joinToString(separator = "\n") { message ->
                "${message.author.name}: ${message.text}"
            }
        return fill(
            answerQuestionTemplate,
            mapOf(
                "artwork_section" to artworkSection(artwork),
                "collection" to formatCollectionIndex(artworks),
                "conversation" to transcript,
                "question" to question,
            ),
        )
    }

    /** Returns the section with [artwork]'s details. */
    fun artworkSection(artwork: Artwork): String =
        fill(artworkSectionTemplate, mapOf("details" to formatDetails(artwork)))

    companion object {
        // Number of most recent chat turns sent as context; keeps input well under the token limit.
        const val MAX_HISTORY_MESSAGES = 6

        // Matches the `{{name}}` placeholders in the prompt templates.
        val PLACEHOLDER = Regex("""\{\{(\w+)\}\}""")

        /** Loads the prompt templates from `res/raw`. */
        fun fromResources(resources: Resources) = PromptTemplates(
            answerQuestionTemplate = resources.readRawText(R.raw.prompt_answer_question),
            artworkSectionTemplate = resources.readRawText(R.raw.prompt_artwork_section),
        )

        /**
         * Returns one short line per artwork, without what it looks like, so questions about other
         * artworks fit within the token limit.
         */
        fun formatCollectionIndex(artworks: List<Artwork>): String =
            artworks.joinToString(separator = "\n") { artwork ->
                with(artwork) {
                    "$catalogNumber. $title, $artist ($artistGender, $artistNationality), " +
                        "$yearPainted. $subjectCategory; $movementGroup; $mediumGroup; " +
                        "$placePainted."
                }
            }

        /** Returns the details of the artwork in the photo, one per line. */
        fun formatDetails(artwork: Artwork): String = with(artwork) {
            listOf(
                "Title: $title",
                "Artist: $artist ($artistLifespan; $artistGender, $artistNationality)",
                "Date: $yearPainted",
                "Type: $artworkType",
                "Medium: $medium",
                "Size: $dimensions",
                "Subject: $subjectCategory",
                "Movement: $movement",
                "Painted in: $placePainted",
                "Museum: $museumLocation",
                "About the artwork: $artworkSummary",
                "About the artist: $artistBio",
            ).joinToString(separator = "\n")
        }

        // Single pass, so placeholder-like text inside a visitor's question is never expanded.
        fun fill(template: String, values: Map<String, String>): String =
            PLACEHOLDER.replace(template.trim()) { match ->
                values[match.groupValues[1]] ?: match.value
            }

        fun Resources.readRawText(@RawRes id: Int): String =
            openRawResource(id).bufferedReader().use { it.readText() }
    }
}
