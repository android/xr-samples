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
import org.junit.Assert.assertEquals
import org.junit.Test

class TouchpadGestureDetectorTest {
    val detector = TouchpadGestureDetector()

    fun gesture(vararg points: Pair<Int, Float>, y: Float = 20f): TouchpadGesture =
        points.map { (action, x) -> detector.onMotionEvent(action, x, y) }.last()

    @Test
    fun downThenUpInPlace_isTap() {
        assertEquals(
            TouchpadGesture.Tap,
            gesture(MotionEvent.ACTION_DOWN to 50f, MotionEvent.ACTION_UP to 53f),
        )
    }

    @Test
    fun smallFingerRollWithinTapSlop_isTap() {
        assertEquals(
            TouchpadGesture.Tap,
            gesture(
                MotionEvent.ACTION_DOWN to 50f,
                MotionEvent.ACTION_MOVE to 70f,
                MotionEvent.ACTION_UP to 60f,
            ),
        )
    }

    @Test
    fun shortForwardSwipe_isSwipeForward() {
        // Below the phone's scaledTouchSlop, but above SWIPE_MIN_DISTANCE_PX.
        assertEquals(
            TouchpadGesture.SwipeForward,
            gesture(
                MotionEvent.ACTION_DOWN to 50f,
                MotionEvent.ACTION_MOVE to 65f,
                MotionEvent.ACTION_UP to 80f,
            ),
        )
    }

    @Test
    fun forwardSwipeAfterBackwardRollAtTouchdown_isSwipeForward() {
        // Net movement is only +20px, but the forward stroke from the furthest-back point is 30px.
        assertEquals(
            TouchpadGesture.SwipeForward,
            gesture(
                MotionEvent.ACTION_DOWN to 50f,
                MotionEvent.ACTION_MOVE to 40f,
                MotionEvent.ACTION_UP to 70f,
            ),
        )
    }

    @Test
    fun backwardSwipe_isNone() {
        assertEquals(
            TouchpadGesture.None,
            gesture(
                MotionEvent.ACTION_DOWN to 120f,
                MotionEvent.ACTION_MOVE to 80f,
                MotionEvent.ACTION_UP to 50f,
            ),
        )
    }

    @Test
    fun verticalSwipe_isNone() {
        assertEquals(
            TouchpadGesture.None,
            listOf(
                detector.onMotionEvent(MotionEvent.ACTION_DOWN, 50f, 20f),
                detector.onMotionEvent(MotionEvent.ACTION_MOVE, 52f, 60f),
                detector.onMotionEvent(MotionEvent.ACTION_UP, 54f, 100f),
            )
                .last(),
        )
    }

    @Test
    fun movementThatReturnsToStart_isNotTap() {
        assertEquals(
            TouchpadGesture.None,
            gesture(
                MotionEvent.ACTION_DOWN to 50f,
                MotionEvent.ACTION_MOVE to 90f,
                MotionEvent.ACTION_UP to 50f,
            ),
        )
    }

    @Test
    fun upWithoutDown_isNone() {
        assertEquals(TouchpadGesture.None, gesture(MotionEvent.ACTION_UP to 50f))
    }

    @Test
    fun cancel_resetsGesture() {
        assertEquals(
            TouchpadGesture.None,
            gesture(
                MotionEvent.ACTION_DOWN to 50f,
                MotionEvent.ACTION_CANCEL to 50f,
                MotionEvent.ACTION_UP to 50f,
            ),
        )
    }
}
