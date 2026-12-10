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

data class Artwork(
    val id: String,
    val catalogNumber: Int,
    val title: String,
    val artist: String,
    val artistLifespan: String,
    val yearPainted: String,
    val artworkType: String,
    val medium: String,
    val dimensions: String,
    val movement: String,
    val museumLocation: String,
    val artistGender: String,
    val artistNationality: String,
    val subjectCategory: String,
    val movementGroup: String,
    val mediumGroup: String,
    val placePainted: String,
    val assetPath: String,
    val visualDescriptors: String,
    val artworkSummary: String,
    val artistBio: String,
) {
    val qrCode: String
        get() = id.uppercase().replace('_', '-')
}
