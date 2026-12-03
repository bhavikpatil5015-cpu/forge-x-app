package com.forgex.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import com.forgex.app.data.ConversationSummary

@Composable
fun ForgeDrawer(
    conversations: List<ConversationSummary>,
    selectedConversationId: String?,
    onNewChat: () -> Unit,
    onSearch: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    ModalDrawerSheet(Modifier.fillMaxHeight().width(320.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 22.dp)) {
            Text("FORGE X", style = MaterialTheme.typography.titleLarge)
            Text(
                "Local workspace",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(20.dp))
            NavigationDrawerItem(
                label = { Text("New chat") },
                selected = false,
                icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                onClick = onNewChat,
            )
            NavigationDrawerItem(
                label = { Text("Search conversations") },
                selected = false,
                icon = { Icon(Icons.Default.Search, contentDescription = null) },
                onClick = onSearch,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "RECENTS",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
        }
        if (conversations.isEmpty()) {
            Text(
                "Your conversations will appear here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp),
            )
        } else {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(conversations, key = ConversationSummary::id) { conversation ->
                    var confirmDelete by remember(conversation.id) { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectConversation(conversation.id) }
                            .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            conversation.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (conversation.id == selectedConversationId) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete ${conversation.title}",
                            )
                        }
                    }
                    if (confirmDelete) {
                        AlertDialog(
                            onDismissRequest = { confirmDelete = false },
                            title = { Text("Delete conversation?") },
                            text = { Text("“${conversation.title}” will be permanently deleted from this device.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    onDeleteConversation(conversation.id)
                                    confirmDelete = false
                                }) { Text("Delete") }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f, fill = true))
        HorizontalDivider()
        Column(Modifier.padding(12.dp)) {
            NavigationDrawerItem(
                label = { Text("Settings") },
                selected = false,
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                onClick = onSettings,
            )
            NavigationDrawerItem(
                label = { Text("Help & about") },
                selected = false,
                icon = { Icon(Icons.Default.Info, contentDescription = null) },
                onClick = onAbout,
            )
        }
    }
}
