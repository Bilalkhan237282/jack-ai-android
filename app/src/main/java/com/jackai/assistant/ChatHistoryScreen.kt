package com.jackai.assistant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun ChatHistoryScreen(
    store: JackLocalDataStore,
    onOpenChat: (String) -> Unit,
    onBack: () -> Unit
) {
    var sessions by remember { mutableStateOf(store.loadChats()) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Chat History", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { showClearDialog = true }, enabled = sessions.isNotEmpty()) {
                Text("Clear")
            }
        }

        if (sessions.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Abhi koi saved chat nahi hai.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(sessions, key = { it.id }) { session ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.weight(1f).clickable { onOpenChat(session.id) }
                            ) {
                                Text(session.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${session.messages.size} messages • " +
                                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                            .format(Date(session.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = {
                                store.deleteChat(session.id)
                                sessions = store.loadChats()
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all chat history?") },
            text = { Text("Yeh is phone par saved tamam chats delete kar dega.") },
            confirmButton = {
                TextButton(onClick = {
                    store.clearChats()
                    sessions = emptyList()
                    showClearDialog = false
                }) { Text("Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}
