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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * Creates navigation state with one back stack per top-level route, saved across configuration
 * changes and process death. [topLevelRoutes] must start with [startRoute].
 *
 * See the multiple back stacks recipe in https://github.com/android/nav3-recipes and the
 * Navigation 3 guide: https://developer.android.com/guide/navigation/navigation-3
 */
@Composable
fun rememberNavigationState(startRoute: NavKey, topLevelRoutes: List<NavKey>): NavigationState {
    require(topLevelRoutes.first() == startRoute) { "topLevelRoutes must start with startRoute" }
    val topLevelIndex = rememberSaveable { mutableIntStateOf(0) }
    val backStacks = topLevelRoutes.associateWith { route -> rememberNavBackStack(route) }
    return remember(topLevelRoutes) { NavigationState(topLevelRoutes, topLevelIndex, backStacks) }
}

/** Holds the back stacks; modified only through [Navigator]. */
class NavigationState(
    val topLevelRoutes: List<NavKey>,
    topLevelIndex: MutableIntState,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    private var topLevelIndex by topLevelIndex
    val startRoute: NavKey = topLevelRoutes.first()

    var topLevelRoute: NavKey
        get() = topLevelRoutes[topLevelIndex]
        set(value) {
            topLevelIndex = topLevelRoutes.indexOf(value)
        }

    val currentBackStack: NavBackStack<NavKey>
        get() = backStacks.getValue(topLevelRoute)

    @Composable
    fun toDecoratedEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val decoratedEntries =
            backStacks.mapValues { (_, stack) ->
                rememberDecoratedNavEntries(
                    backStack = stack,
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                    entryProvider = entryProvider,
                )
            }
        val routesInUse =
            if (topLevelRoute == startRoute) {
                listOf(startRoute)
            } else {
                listOf(startRoute, topLevelRoute)
            }
        return routesInUse.flatMap { decoratedEntries.getValue(it) }
    }
}

/** Handles navigation events by updating [NavigationState]. */
class Navigator(val state: NavigationState) {
    fun navigate(route: NavKey) {
        if (route in state.backStacks) {
            state.topLevelRoute = route
        } else {
            state.currentBackStack.add(route)
        }
    }

    fun navigateReplacing(route: NavKey, replaces: (NavKey) -> Boolean) {
        state.currentBackStack.removeAll(replaces)
        state.currentBackStack.add(route)
    }

    fun goBack() {
        val stack = state.currentBackStack
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            state.topLevelRoute != state.startRoute -> state.topLevelRoute = state.startRoute
        }
    }
}
