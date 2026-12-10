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
package com.example.museumguide.navigation

import androidx.compose.runtime.mutableIntStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {
    val routes = listOf<NavKey>(Home, ArtworkList)
    val state =
        NavigationState(
            topLevelRoutes = routes,
            topLevelIndex = mutableIntStateOf(0),
            backStacks = routes.associateWith { NavBackStack(it) },
        )
    val navigator = Navigator(state)

    @Test
    fun navigate_topLevelRoute_switchesTabsWithoutPushing() {
        navigator.navigate(ArtworkList)

        assertEquals(ArtworkList, state.topLevelRoute)
        assertEquals(listOf<NavKey>(Home), state.backStacks.getValue(Home).toList())
        assertEquals(listOf<NavKey>(ArtworkList), state.backStacks.getValue(ArtworkList).toList())
    }

    @Test
    fun navigate_subRoute_pushesOntoCurrentTab() {
        navigator.navigate(Conversation)

        assertEquals(listOf(Home, Conversation), state.currentBackStack.toList())
    }

    @Test
    fun navigateReplacing_replacesOpenDetail() {
        navigator.navigate(ArtworkList)
        navigator.navigate(ArtworkDetail("a"))

        navigator.navigateReplacing(ArtworkDetail("b")) { it is ArtworkDetail }

        assertEquals(listOf(ArtworkList, ArtworkDetail("b")), state.currentBackStack.toList())
    }

    @Test
    fun goBack_fromOtherTabRoot_returnsToStartTabAndKeepsItsStack() {
        navigator.navigate(Conversation)
        navigator.navigate(ArtworkList)

        navigator.goBack()

        assertEquals(Home, state.topLevelRoute)
        assertEquals(listOf(Home, Conversation), state.currentBackStack.toList())
    }

    @Test
    fun goBack_twiceFromSubRoute_neverPopsStartRoot() {
        navigator.navigate(Conversation)

        navigator.goBack()
        navigator.goBack()

        assertEquals(Home, state.topLevelRoute)
        assertEquals(listOf<NavKey>(Home), state.currentBackStack.toList())
    }
}
