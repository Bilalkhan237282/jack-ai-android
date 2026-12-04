package com.jackai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

            var showSettings by remember {
                mutableStateOf(false)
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
                if (showSettings) {
                    SettingsScreen(
                        settings = settings,
                        onBack = { showSettings = false },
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
                        }
                    )
                } else {
                    HomeScreen(
                        settings = settings,
                        onSettings = {
                            showSettings = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    settings: JackSettings,
    onSettings: () -> Unit
) {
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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "JACK AI",
                color = Color(0xFF36C9FF),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            TextButton(onClick = onSettings) {
                Text("SETTINGS", color = Color(0xFF36C9FF))
            }
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(145.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF087BFF),
                            Color(0xFF19D9FF)
                        )
                    ),
                    RoundedCornerShape(100.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "J",
                fontSize = 76.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Hello! I am JACK AI",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Language: ${settings.language}",
            color = Color.LightGray
        )

        Text(
            "Personality: ${settings.personality}",
            color = Color.LightGray
        )

        Spacer(Modifier.weight(1f))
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

        Spacer(Modifier.height(24.dp))

        Text(
            "Your settings are saved automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(30.dp))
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
