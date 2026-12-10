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
package com.example.museumguide.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.museumguide.R
import com.example.museumguide.data.ChatMessage
import com.example.museumguide.data.ChatMessage.Author

/**
 * Messages, suggested questions, and the question input. Shared by the conversation card on the
 * main screen and the expanded conversation screen.
 */
@Composable
fun ConversationContent(
    uiState: HomeUiState,
    onAskQuestion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Grid(
        modifier = modifier.fillMaxSize(),
        config = {
            column(1f)
            // A 0.dp minimum stops Grid from asking the message list for its intrinsic height,
            // which lazy lists can't provide.
            row(GridTrackSize.MinMax(0.dp, 1.fr))
            if (uiState.capturedImage != null) row(GridTrackSize.Auto)
            row(GridTrackSize.Auto)
        },
    ) {
        if (uiState.capturedImage == null) {
            Text(
                text = stringResource(R.string.conversation_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .wrapContentSize(),
            )
        } else {
            MessageList(messages = uiState.messages)
            SuggestedQuestions(enabled = uiState.canAskQuestion, onAskQuestion = onAskQuestion)
        }
        QuestionInput(
            enabled = uiState.canAskQuestion,
            isGenerating = uiState.isGenerating,
            onSend = onAskQuestion,
        )
    }
}

/** Shows ViewModel errors in [snackbarHostState], then marks them as handled. */
@Composable
fun ErrorSnackbarEffect(
    errorMessage: String?,
    snackbarHostState: SnackbarHostState,
    onDismissError: () -> Unit,
) {
    val currentOnDismissError by rememberUpdatedState(onDismissError)
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            currentOnDismissError()
        }
    }
}

@Composable
fun MessageList(messages: List<ChatMessage>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(messages, key = { it.id }, contentType = { it.author }) { message ->
            MessageBubble(message)
        }
    }
}

@Composable
fun SuggestedQuestions(
    enabled: Boolean,
    onAskQuestion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val suggestions =
        listOf(R.string.suggestion_artist, R.string.suggestion_type, R.string.suggestion_more)
    // Only three chips, so a scrolling FlexBox rather than a LazyRow.
    FlexBox(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        config = { gap(8.dp) },
    ) {
        suggestions.forEach { suggestionRes ->
            val suggestion = stringResource(suggestionRes)
            SuggestionChip(
                onClick = { onAskQuestion(suggestion) },
                enabled = enabled,
                label = { Text(suggestion) },
            )
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage, modifier: Modifier = Modifier) {
    val isVisitor = message.author == Author.Visitor
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isVisitor) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = stringResource(if (isVisitor) R.string.you else R.string.guide),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color =
                if (isVisitor) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(top = 4.dp),
        ) {
            Text(
                text = message.text.ifEmpty { stringResource(R.string.guide_thinking) },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
fun QuestionInput(
    enabled: Boolean,
    isGenerating: Boolean,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var question by rememberSerializable { mutableStateOf("") }
    val send = {
        if (question.isNotBlank()) {
            onSend(question)
            question = ""
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            placeholder = {
                Text(
                    stringResource(
                        if (isGenerating) R.string.guide_thinking else R.string.ask_question_hint,
                    ),
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (enabled) send() }),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = send, enabled = enabled && question.isNotBlank()) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.send_question),
            )
        }
    }
}

/** Mutes or unmutes the guide's spoken replies; the icon shows whether the guide is muted. */
@Composable
fun MuteGuideButton(
    isGuideMuted: Boolean,
    onToggleGuideMuted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggleGuideMuted, modifier = modifier) {
        if (isGuideMuted) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = stringResource(R.string.unmute_guide),
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringResource(R.string.mute_guide),
            )
        }
    }
}
