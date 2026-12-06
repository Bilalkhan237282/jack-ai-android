
package com.jackai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = SettingsRepository(applicationContext)

        setContent {
            val settings by repository.settings.collectAsState(
                initial = JackSettings()
            )

            val messages = remember {
                mutableStateListOf<JackChatMessage>()
            }

            var showSettings by remember { mutableStateOf(false) }
            var sending by remember { mutableStateOf(false) }

            val scope = rememberCoroutineScope()

            val colors = if (settings.darkTheme) {
                darkColorScheme(
                    primary = Color(0xFF19BFFF),
                    background = Color(0xFF080D20),
                    surface = Color(0xFF111A35)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF087BCE),
                    background = Color(0xFFF4F7FC),
                    surface = Color.White
                )
            }

            MaterialTheme(colorScheme = colors) {
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        onBack = { showSettings = false },
                        onThemeChange = {
                            scope.launch { repository.setDarkTheme(it) }
                        },
                        onLanguageChange = {
                            scope.launch { repository.setLanguage(it) }
                        },
                        onPersonalityChange = {
                            scope.launch { repository.setPersonality(it) }
                        }
                    )
                } else {
                    ChatScreen(
                        messages = messages,
                        sending = sending,
                        onSettings = { showSettings = true },
                        onSend = { userText ->
                            if (!sending && userText.isNotBlank()) {
                                messages.add(
                                    JackChatMessage("user", userText)
                                )
                                messages.add(
                                    JackChatMessage("assistant", "")
                                )
                                sending = true

                                val requestMessages =
                                    messages.dropLast(1).toList()

                                JackChatApi.streamReply(
                                    messages = requestMessages,
                                    personality = settings.personality,
                                    onDelta = { piece ->
                                        runOnUiThread {
                                            val index = messages.lastIndex
                                            if (index >= 0 &&
                                                messages[index].role == "assistant"
                                            ) {
                                                val old = messages[index]
                                                messages[index] = old.copy(
                                                    content = old.content + piece
                                                )
                                            }
                                        }
                                    },
                                    onError = { error ->
                                        runOnUiThread {
                                            val index = messages.lastIndex
                                            if (index >= 0) {
                                                messages[index] =
                                                    JackChatMessage(
                                                        "assistant",
                                                        "Connection error: $error"
                                                    )
                                            }
                                            sending = false
                                        }
                                    },
                                    onComplete = {
                                        runOnUiThread {
                                            sending = false
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    messages: List<JackChatMessage>,
    sending: Boolean,
    onSettings: () -> Unit,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF101D46),
                        Color(0xFF080D20),
                        Color(0xFF030713)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111A35))
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "JACK AI",
                    color = Color(0xFF36C9FF),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Your AI Assistant",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }

            TextButton(onClick = onSettings) {
                Text("SETTINGS", color = Color(0xFF36C9FF))
            }
        }

        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "J",
                    color = Color.White,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF087BFF),
                                    Color(0xFF19D9FF)
                                )
                            ),
                            RoundedCornerShape(100.dp)
                        )
                        .padding(horizontal = 35.dp, vertical = 15.dp)
                )

                Spacer(Modifier.height(22.dp))

                Text(
                    "Hello! I am JACK AI",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "How can I help you today?",
                    color = Color.LightGray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                reverseLayout = false,
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                itemsIndexed(messages) { _, message ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.role == "user") {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .padding(vertical = 5.dp)
                                .background(
                                    if (message.role == "user") {
                                        Color(0xFF075CA8)
                                    } else {
                                        Color(0xFF172443)
                                    },
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(13.dp)
                        ) {
                            Text(
                                if (message.role == "user") "You" else "JACK AI",
                                color = Color(0xFF36C9FF),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                message.content.ifEmpty {
                                    if (sending && message.role == "assistant") {
                                        "JACK is thinking..."
                                    } else {
                                        ""
                                    }
                                },
                                color = Color.White,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111A35))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Message JACK AI...")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        val text = input.trim()
                        if (text.isNotEmpty() && !sending) {
                            onSend(text)
                            input = ""
                        }
                    }
                )
            )

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty() && !sending) {
                        onSend(text)
                        input = ""
                    }
                },
                enabled = !sending && input.isNotBlank()
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: JackSettings,
    onBack: () -> Unit,
    onThemeChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onPersonalityChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "JACK AI Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(24.dp))

        SettingCard {
            Text("Appearance", fontSize = 19.sp, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dark Theme")
                Switch(
                    checked = settings.darkTheme,
                    onCheckedChange = onThemeChange
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("Language", fontSize = 19.sp, fontWeight = FontWeight.Bold)

            ChoiceMenu(
                current = settings.language,
                choices = listOf("Auto", "Roman Urdu", "English", "Hindi"),
                onSelect = onLanguageChange
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("AI Personality", fontSize = 19.sp, fontWeight = FontWeight.Bold)

            ChoiceMenu(
                current = settings.personality,
                choices = listOf(
                    "Friendly",
                    "Professional",
                    "Funny",
                    "Calm",
                    "Teacher",
                    "Creative",
                    "Concise",
                    "Motivational",
                    "Tech Expert",
                    "Storyteller"
                ),
                onSelect = onPersonalityChange
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Your settings are saved automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun ChoiceMenu(
    current: String,
    choices: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(current, modifier = Modifier.weight(1f))
            Text("▼")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice) },
                    onClick = {
                        onSelect(choice)
                        expanded = false
                    }
                )
            }
        }
    }
}
