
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.UUID

private enum class JackScreen {
    HOME, CHAT, SETTINGS, HISTORY, MEMORY,
    VOICE, PHONE, PDF, WEBSITE, AUTOMATION
}

private val JackRed = Color(0xFFFF1744)
private val JackBlack = Color(0xFF080808)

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
                mutableStateOf(JackScreen.HOME)
            }

            var activeChatId by remember {
                mutableStateOf(UUID.randomUUID().toString())
            }

            val scope = rememberCoroutineScope()

            val colors = if (settings.darkTheme) {
                darkColorScheme(
                    primary = JackRed,
                    onPrimary = Color.White,
                    background = JackBlack,
                    surface = Color(0xFF171717),
                    onBackground = Color.White,
                    onSurface = Color.White,
                    secondary = Color(0xFFFF526F)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFFD50032),
                    background = Color(0xFFF7F7F7),
                    surface = Color.White
                )
            }

            MaterialTheme(colorScheme = colors) {

                when (currentScreen) {

                    JackScreen.HOME -> {
                        HomeScreen(
                            onChat = {
                                currentScreen = JackScreen.CHAT
                            },
                            onMemory = {
                                currentScreen = JackScreen.MEMORY
                            },
                            onPdf = {
                                currentScreen = JackScreen.PDF
                            },
                            onWebsite = {
                                currentScreen = JackScreen.WEBSITE
                            },
                            onAutomation = {
                                currentScreen = JackScreen.AUTOMATION
                            },
                            onPhone = {
                                currentScreen = JackScreen.PHONE
                            },
                            onVoice = {
                                currentScreen = JackScreen.VOICE
                            },
                            onHistory = {
                                currentScreen = JackScreen.HISTORY
                            },
                            onSettings = {
                                currentScreen = JackScreen.SETTINGS
                            }
                        )
                    }

                    JackScreen.CHAT -> {
                        key(activeChatId) {
                            Box(Modifier.fillMaxSize()) {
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

                                FloatingJackOrb(
                                    onClick = {
                                        currentScreen = JackScreen.VOICE
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(
                                            end = 14.dp,
                                            bottom = 88.dp
                                        )
                                )
                            }
                        }
                    }

                    JackScreen.SETTINGS -> {
                        SettingsScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.HOME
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
                            },
                            onAutomation = {
                                currentScreen = JackScreen.AUTOMATION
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
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.MEMORY -> {
                        SmartMemoryScreen(
                            store = localStore,
                            onBack = {
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.VOICE -> {
                        VoiceAssistantScreen(
                            settings = settings,
                            store = localStore,
                            onBack = {
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.PHONE -> {
                        PhoneControlsScreen(
                            onBack = {
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.PDF -> {
                        PdfReaderScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.WEBSITE -> {
                        WebsiteForgeScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.HOME
                            }
                        )
                    }

                    JackScreen.AUTOMATION -> {
                        AutomationScreen(
                            settings = settings,
                            onBack = {
                                currentScreen = JackScreen.HOME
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
    onWebsite: () -> Unit,
    onAutomation: () -> Unit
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
            Spacer(Modifier.height(10.dp))
            ChoiceMenu(
                current = settings.language,
                choices = listOf("Auto", "Roman Urdu", "English", "Hindi"),
                onSelect = onLanguageChange
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("AI Personality", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            ChoiceMenu(
                current = settings.personality,
                choices = listOf(
                    "Friendly", "Professional", "Funny", "Calm",
                    "Teacher", "Creative", "Concise", "Motivational",
                    "Tech Expert", "Storyteller"
                ),
                onSelect = onPersonalityChange
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("Voice Assistant", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("JACK se bol kar baat karein.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onVoice,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Voice Assistant")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("Phone Controls", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Phone apps aur settings ke shortcuts.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onPhone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Phone Controls")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("PDF Reader", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("PDF documents parhein aur un par sawal karein.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onPdf,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open PDF Reader")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("Website Forge", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Ideas se website ka code generate karein.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onWebsite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Website Forge")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("AI Automation", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Tasks ke liye step-by-step workflows banwayein.")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAutomation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open AI Automation")
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            Text("Your Data", fontSize = 19.sp, fontWeight = FontWeight.Bold)

            Button(
                onClick = onHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Chat History")
            }

            OutlinedButton(
                onClick = onMemory,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Smart Memory")
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Your settings are stored on this device.",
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
