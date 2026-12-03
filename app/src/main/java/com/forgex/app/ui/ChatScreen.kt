package com.forgex.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.forgex.app.data.MessageEntity

@Composable
fun ChatScreen(
    title: String,
    messages: List<MessageEntity>,
    isSavingMessage: Boolean,
    isGenerating: Boolean,
    streamingResponse: String,
    selectedModel: String,
    hasProviderKey: Boolean,
    canRetry: Boolean,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
    onModelStatus: () -> Unit,
    onCancelGeneration: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var showAgentInfo by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Default.Menu, contentDescription = "Open navigation")
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            IconButton(onClick = onNewChat) {
                Icon(Icons.Default.Add, contentDescription = "Start a new chat")
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onModelStatus) {
                Text(
                    when {
                        !hasProviderKey -> "Connect OpenRouter"
                        selectedModel.isBlank() -> "Choose a model"
                        else -> selectedModel.substringAfterLast("/")
                    },
                    maxLines = 1,
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { showAgentInfo = true }) {
                Icon(Icons.Default.SmartToy, contentDescription = null)
                Text("  Agent")
            }
        }

        if (messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("A clear space to think.", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Conversation history is stored on this device. Prompts are sent to OpenRouter when you request AI responses.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp,
                    vertical = 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(messages, key = MessageEntity::id) { message ->
                    MessageBubble(message)
                }
                if (isGenerating) {
                    item(key = "streaming-response") {
                        StreamingBubble(streamingResponse)
                    }
                }
                if (canRetry) {
                    item(key = "retry-response") {
                        TextButton(onClick = onRetry) { Text("Retry AI response") }
                    }
                }
                if (messages.isNotEmpty()) item {
                    Text(
                        "Conversation stored on this device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                }
            }
        }

        Composer(
            draft = draft,
            isSavingMessage = isSavingMessage,
            isGenerating = isGenerating,
            onDraftChange = { draft = it },
            onSend = {
                val submittedMessage = draft
                onSend(submittedMessage) {
                    if (draft == submittedMessage) draft = ""
                }
            },
            onCancel = onCancelGeneration,
        )
    }

    if (showAgentInfo) {
        AlertDialog(
            onDismissRequest = { showAgentInfo = false },
            title = { Text("Coding agent unavailable") },
            text = { Text("OpenCode and Termux execution are not connected in this build. No agent task has been started.") },
            confirmButton = {
                TextButton(onClick = { showAgentInfo = false }) { Text("OK") }
            },
        )
    }
}

@Composable
private fun MessageBubble(message: MessageEntity) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.role == "user") Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (message.role == "user") {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.surface
            },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 680.dp),
        ) {
            SelectionContainer {
                Text(
                    message.content,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun StreamingBubble(response: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 680.dp),
        ) {
            Text(
                response.ifBlank { "Thinking…" },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = if (response.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Composer(
    draft: String,
    isSavingMessage: Boolean,
    isGenerating: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.weight(1f),
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState())
                    .semantics { contentDescription = "Message input" },
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                minLines = 1,
                maxLines = 6,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draft.isNotBlank() && !isSavingMessage && !isGenerating) onSend()
                    },
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (draft.isEmpty()) {
                            Text(
                                "Message Forge X",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        FilledIconButton(
            onClick = if (isGenerating) onCancel else onSend,
            enabled = isGenerating || (draft.isNotBlank() && !isSavingMessage),
            modifier = Modifier.padding(bottom = 1.dp),
        ) {
            Icon(
                if (isGenerating) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.Send,
                contentDescription = if (isGenerating) "Stop response" else "Send message",
            )
        }
    }
}
