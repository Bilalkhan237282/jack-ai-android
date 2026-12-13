
package com.jackai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import java.util.UUID

private enum class JackScreen {
    CHAT, SETTINGS, HISTORY, MEMORY, VOICE, PHONE, PDF, WEBSITE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = SettingsRepository(applicationContext)
        val localStore = JackLocalDataStore(applicationContext)

        setContent {
            val settings by repository.settings.collectAsState(
                initial = JackSettings()
            )

            var currentScreen by remember {
                mutableStateOf(JackScreen.CHAT)
            }

            var activeChatId by remember {
                mutableStateOf(UUID.randomUUID().toString())
            }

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
                when (currentScreen) {

                    JackScreen.CHAT -> {
                        key(activeChatId) {
                            ChatScreen(
                                settings = settings,
                                store = localStore,
                                sessionId = activeChatId,
                                onSettings = {
                                    currentScreen = JackScreen.SETTINGS
                                },
                                onHistory = {
                                    currentScreen = JackScreen.HISTORY
                                },
                                onNewChat = {
                                    activeChatId =
                                        UUID.randomUUID().toString()
                                }
                            )
                        }
                    }

                    JackScreen.SETTINGS -> {
                        SettingsScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.CHAT
                            },
                            onThemeChange = {
                                scope.launch {
                                    repository.setDarkTheme(it)
                                }
                            },
                            onLanguageChange = {
                                scope.launch {
                                    repository.setLanguage(it)
                                }
                            },
                            onPersonalityChange = {
                                scope.launch {
                                    repository.setPersonality(it)
                                }
                            },
                            onHistory = {
                                currentScreen = JackScreen.HISTORY
                            },
                            onMemory = {
                                currentScreen = JackScreen.MEMORY
                            },
                            onVoice = {
                                currentScreen = JackScreen.VOICE
                            },
                            onPhone = {
                                currentScreen = JackScreen.PHONE
                            },
                            onPdf = {
                                currentScreen = JackScreen.PDF
                            },
                            onWebsite = {
                                currentScreen = JackScreen.WEBSITE
                            }
                        )
                    }

                    JackScreen.HISTORY -> {
                        ChatHistoryScreen(
                            store = localStore,
                            onOpenChat = { id ->
                                activeChatId = id
                                currentScreen = JackScreen.CHAT
                            },
                            onBack = {
                                currentScreen = JackScreen.CHAT
                            }
                        )
                    }

                    JackScreen.MEMORY -> {
                        SmartMemoryScreen(
                            store = localStore,
                            onBack = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }

                    JackScreen.VOICE -> {
                        VoiceAssistantScreen(
                            settings = settings,
                            store = localStore,
                            onBack = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }

                    JackScreen.PHONE -> {
                        PhoneControlsScreen(
                            onBack = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }

                    JackScreen.PDF -> {
                        PdfReaderScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }

                    JackScreen.WEBSITE -> {
                        WebsiteForgeScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }
                }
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
    onPersonalityChange: (String) -> Unit,
    onHistory: () -> Unit,
    onMemory: () -> Unit,
    onVoice: () -> Unit,
    onPhone: () -> Unit,
    onPdf: () -> Unit,
    onWebsite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "JACK AI Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        SettingCard {
            Text(
                "Appearance",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Dark Theme")
                    Text(
                        if (settings.darkTheme) "Enabled" else "Disabled",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }

                Switch(
                    checked = settings.darkTheme,
                    onCheckedChange = onThemeChange
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "Language",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            ChoiceMenu(
                current = settings.language,
                choices = listOf(
                    "Auto",
                    "Roman Urdu",
                    "English",
                    "Hindi"
                ),
                onSelect = onLanguageChange
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "AI Personality",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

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

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "Voice Assistant",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "JACK se bol kar baat karein aur jawab awaaz mein sunein.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onVoice,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open JACK Voice Assistant")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "Phone Controls",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "WhatsApp, YouTube, Camera aur Phone Settings open karein.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onPhone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Phone Controls")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "PDF Reader",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "PDF documents read karein, summary lein aur JACK se sawalat poochhein.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onPdf,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open JACK PDF Reader")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "Website Forge",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Apna idea likhein aur JACK se website generate karwayein.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onWebsite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Website Forge")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text(
                "Your Data",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Chat History")
            }

            OutlinedButton(
                onClick = onMemory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Smart Memory")
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Settings and saved chats are stored on this device.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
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
    var expanded by remember {
        mutableStateOf(false)
    }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                current,
                modifier = Modifier.weight(1f)
            )
            Text("▼")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 360.dp)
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
