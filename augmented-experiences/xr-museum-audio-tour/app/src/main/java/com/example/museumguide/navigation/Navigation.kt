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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.museumguide.R
import com.example.museumguide.data.MuseumCatalogDataSource
import com.example.museumguide.ui.artworks.ArtworkDetailScreen
import com.example.museumguide.ui.artworks.ArtworkListScreen
import com.example.museumguide.ui.home.ConversationScreen
import com.example.museumguide.ui.home.HomeScreen

/** Top-level routes, in navigation bar order. [Home] is the start route. */
val TOP_LEVEL_ROUTES: List<NavKey> = listOf(Home, ArtworkList)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MainNavigation(modifier: Modifier = Modifier) {
    val navigationState =
        rememberNavigationState(startRoute = Home, topLevelRoutes = TOP_LEVEL_ROUTES)
    val navigator = remember(navigationState) { Navigator(navigationState) }

    // Shows the artwork list and detail side by side on wide windows, one at a time on narrow ones.
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
    val entryProvider =
        entryProvider {
            entry<Home> {
                HomeScreen(
                    onExpandConversation = dropUnlessResumed { navigator.navigate(Conversation) },
                )
            }
            entry<Conversation> {
                ConversationScreen(
                    onBack = dropUnlessResumed { navigator.goBack() },
                )
            }
            entry<ArtworkList>(
                // On wide windows the detail pane opens on the first artwork.
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = {
                        ArtworkDetailScreen(
                            artworkId = MuseumCatalogDataSource.artworks.first().id,
                            showBackButton = false,
                            onBack = {},
                        )
                    },
                ),
            ) {
                val lifecycleOwner = LocalLifecycleOwner.current
                ArtworkListScreen(
                    onArtworkClick = { artwork ->
                        if (lifecycleOwner.lifecycle.currentState.isAtLeast(
                                Lifecycle.State.RESUMED,
                            )
                        ) {
                            navigator.navigateReplacing(ArtworkDetail(artwork.id)) {
                                it is ArtworkDetail
                            }
                        }
                    },
                )
            }
            entry<ArtworkDetail>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                val isTwoPane = LocalListDetailSceneScope.current != null
                ArtworkDetailScreen(
                    artworkId = key.artworkId,
                    showBackButton = !isTwoPane,
                    onBack = dropUnlessResumed { navigator.goBack() },
                )
            }
        }

    // Shows a navigation bar on phones and a navigation rail on larger screens.
    NavigationSuiteScaffold(
        modifier = modifier,
        navigationSuiteItems = {
            item(
                selected = navigationState.topLevelRoute == Home,
                onClick = { navigator.navigate(Home) },
                icon = { Icon(imageVector = Icons.Default.Home, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_live_tour)) },
            )
            item(
                selected = navigationState.topLevelRoute == ArtworkList,
                onClick = { navigator.navigate(ArtworkList) },
                icon = { Icon(imageVector = Icons.Default.Image, contentDescription = null) },
                label = { Text(stringResource(R.string.nav_artworks)) },
            )
        },
    ) {
        NavDisplay(
            entries = navigationState.toDecoratedEntries(entryProvider),
            onBack = navigator::goBack,
            sceneStrategies = listOf(listDetailStrategy),
        )
    }
}
