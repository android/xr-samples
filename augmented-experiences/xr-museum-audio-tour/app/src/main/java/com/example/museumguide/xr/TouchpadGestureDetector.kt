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
package com.example.museumguide.xr

import android.view.MotionEvent
import kotlin.math.abs

/** A completed gesture on the glasses' touchpad. */
enum class TouchpadGesture { None, Tap, SwipeForward }

/**
 * Turns raw touchpad [MotionEvent]s from the glasses' frames into taps and forward swipes. It uses
 * raw touchpad distances because the phone's `scaledTouchSlop` would swallow short swipes.
 * - **Tap:** the finger never moves more than [tapSlop] from where it went down.
 * - **Swipe forward:** a mostly horizontal forward movement of at least [minSwipeDistance],
 *   measured from the furthest-back point so a slight backward roll at touchdown doesn't count
 *   against it.
 * - Anything else, such as a vertical volume swipe or the backward (system Back) swipe, is
 *   [TouchpadGesture.None].
 */
class TouchpadGestureDetector(
    val tapSlop: Float = TAP_SLOP_PX,
    val minSwipeDistance: Float = SWIPE_MIN_DISTANCE_PX,
) {
    private var isTracking = false
    private var downX = 0f
    private var downY = 0f
    private var minX = 0f
    private var minXAtY = 0f
    private var maxDisplacement = 0f
    private var maxDisplacementY = 0f

    /** Returns the gesture that [actionMasked] completes, if any. */
    fun onMotionEvent(actionMasked: Int, x: Float, y: Float): TouchpadGesture {
        when (actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isTracking = true
                downX = x
                downY = y
                minX = x
                minXAtY = y
                maxDisplacement = 0f
                maxDisplacementY = 0f
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isTracking) return TouchpadGesture.None
                val displacementY = abs(y - downY)
                maxDisplacement = maxOf(maxDisplacement, abs(x - downX), displacementY)
                maxDisplacementY = maxOf(maxDisplacementY, displacementY)
                if (x < minX) {
                    minX = x
                    minXAtY = y
                }
            }

            MotionEvent.ACTION_UP -> {
                if (!isTracking) return TouchpadGesture.None
                isTracking = false
                return classifyStroke(x, y)
            }

            MotionEvent.ACTION_CANCEL -> isTracking = false
        }
        return TouchpadGesture.None
    }

    private fun classifyStroke(upX: Float, upY: Float): TouchpadGesture {
        val dx = upX - downX
        val dy = upY - downY
        maxDisplacementY = maxOf(maxDisplacementY, abs(dy))
        val forwardDx = upX - minX
        val forwardDy = upY - minXAtY
        val isSwipeForward =
            (dx >= minSwipeDistance && abs(dx) > abs(dy)) ||
                (
                    dx > 0f &&
                        forwardDx >= minSwipeDistance &&
                        abs(forwardDx) > abs(forwardDy) &&
                        abs(forwardDx) > abs(dy) &&
                        abs(forwardDx) > maxDisplacementY
                    )
        val isTap = maxDisplacement <= tapSlop && abs(dx) <= tapSlop && abs(dy) <= tapSlop
        return when {
            isSwipeForward -> TouchpadGesture.SwipeForward
            isTap -> TouchpadGesture.Tap
            else -> TouchpadGesture.None
        }
    }

    companion object {
        /**
         * Most a finger can move, in raw glasses touchpad pixels, and still count as a tap. Just
         * below [SWIPE_MIN_DISTANCE_PX], so there's no dead zone between a tap and a swipe.
         */
        const val TAP_SLOP_PX = 26f

        /** Shortest forward swipe, in raw glasses touchpad pixels. */
        const val SWIPE_MIN_DISTANCE_PX = 27f
    }
}
