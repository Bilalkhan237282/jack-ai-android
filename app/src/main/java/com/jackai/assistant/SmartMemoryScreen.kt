
package com.jackai.assistant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SmartMemoryScreen(
    store: JackLocalDataStore,
    onBack: () -> Unit
) {
    var enabled by remember {
        mutableStateOf(store.isMemoryEnabled())
    }

    var memories by remember {
        mutableStateOf(store.loadMemories())
    }

    var draft by remember { mutableStateOf("") }
    var pendingMemory by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Back")
        }

        Text(
            "Smart Memory",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "JACK sirf woh baatein save karega jinhein tum khud approve karoge."
        )

        Spacer(Modifier.height(12.dp))

        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Smart Memory")
                    Text(
                        "Saved memories replies mein tabhi use hongi jab ON ho."
                    )
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        store.setMemoryEnabled(it)
                    }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = draft,
            onValueChange = {
                if (it.length <= 300) {
                    draft = it
                }
                saveError = ""
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Memory you want JACK to remember")
            },
            placeholder = {
                Text("Example: Reply to me in Roman Urdu.")
            },
            supportingText = {
                Text("${draft.length}/300")
            }
        )

        if (saveError.isNotBlank()) {
            Text(
                saveError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            "Passwords, OTPs, phone/email, CNIC, card numbers aur exact home address save na karein.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                saveError = ""
                pendingMemory = draft.trim()
            },
            enabled = draft.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Review and save memory")
        }

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Approved memories",
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(
                onClick = {
                    showClearDialog = true
                },
                enabled = memories.isNotEmpty()
            ) {
                Text("Clear all")
            }
        }

        if (memories.isEmpty()) {
            Text("Abhi koi memory save nahi hai.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    memories,
                    key = { it.id }
                ) { memory ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                memory.text,
                                modifier = Modifier.weight(1f)
                            )

                            TextButton(
                                onClick = {
                                    store.deleteMemory(memory.id)
                                    memories = store.loadMemories()
                                }
                            ) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingMemory?.let { textToSave ->
        AlertDialog(
            onDismissRequest = {
                pendingMemory = null
            },

            title = {
                Text("Approve this memory?")
            },

            text = {
                Text(
                    "JACK is baat ko is device par save karega:\n\n$textToSave"
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            val saved = store.addMemory(textToSave)

                            if (saved) {
                                memories = store.loadMemories()
                                draft = ""
                                saveError = ""
                                pendingMemory = null
                            } else {
                                saveError =
                                    "Ye memory sensitive ya duplicate hai, is liye save nahi hui."
                                pendingMemory = null
                            }
                        } catch (error: Exception) {
                            saveError =
                                error.message ?: "Memory save nahi ho saki."
                            pendingMemory = null
                        }
                    }
                ) {
                    Text("Approve and save")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        pendingMemory = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                showClearDialog = false
            },

            title = {
                Text("Delete all memories?")
            },

            text = {
                Text(
                    "Yeh tamam approved memories is device se delete kar dega."
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        store.clearMemories()
                        memories = emptyList()
                        showClearDialog = false
                    }
                ) {
                    Text("Delete all")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
