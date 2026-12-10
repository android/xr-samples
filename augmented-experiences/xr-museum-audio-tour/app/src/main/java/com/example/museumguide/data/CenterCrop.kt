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
import android.graphics.Rect

/**
 * Returns the middle of a [width] by [height] photo zoomed in by [zoom], with its left and top
 * edges on even pixels.
 */
fun centerCropRect(width: Int, height: Int, zoom: Float): Rect {
    val cropWidth = (width / zoom).toInt().coerceIn(2, width)
    val cropHeight = (height / zoom).toInt().coerceIn(2, height)
    val left = ((width - cropWidth) / 2) and 1.inv()
    val top = ((height - cropHeight) / 2) and 1.inv()
    return Rect(left, top, left + cropWidth, top + cropHeight)
}

/** Returns the middle of [photo] zoomed in by [zoom]. */
fun cropCenter(photo: Bitmap, zoom: Float): Bitmap {
    if (zoom <= 1f || photo.width < 2 || photo.height < 2) return photo
    val crop = centerCropRect(photo.width, photo.height, zoom)
    return Bitmap.createBitmap(photo, crop.left, crop.top, crop.width(), crop.height())
}
