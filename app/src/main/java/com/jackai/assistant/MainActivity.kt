
package com.jackai.assistant

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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

private data class ChatMessage(
    val role: String,
    val content: String
)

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
                        onBack = {
                            showSettings = false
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
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "assistant",
                "Hello! I am JACK AI. Kya help chahiye?"
            )
        )
    }

    var input by remember {
        mutableStateOf("")
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    val listState = rememberLazyListState()
    val handler = remember {
        Handler(Looper.getMainLooper())
    }

    fun sendMessage() {
        val question = input.trim()

        if (question.isEmpty() || isLoading) return

        messages.add(
            ChatMessage("user", question)
        )

        input = ""
        isLoading = true

        messages.add(
            ChatMessage("assistant", "")
        )

        val apiMessages = messages
            .dropLast(1)
            .filter { it.content.isNotBlank() }
            .map {
                JackChatMessage(
                    role = it.role,
                    content = it.content
                )
            }

        JackChatApi.streamReply(
            messages = apiMessages,
            personality = settings.personality,

            onDelta = { part ->
                handler.post {
                    val index = messages.lastIndex

                    if (index >= 0 &&
                        messages[index].role == "assistant"
                    ) {
                        messages[index] =
                            messages[index].copy(
                                content = messages[index].content + part
                            )
                    }
                }
            },

            onError = { error ->
                handler.post {
                    val index = messages.lastIndex

                    if (index >= 0 &&
                        messages[index].role == "assistant" &&
                        messages[index].content.isBlank()
                    ) {
                        messages[index] =
                            messages[index].copy(
                                content = "Connection error: $error"
                            )
                    }

                    isLoading = false
                }
            },

            onComplete = {
                handler.post {
                    isLoading = false
                }
            }
        )
    }

    LaunchedEffect(
        messages.size,
        messages.lastOrNull()?.content
    ) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(
                messages.lastIndex
            )
        }
    }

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
            .imePadding()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "JACK AI",
                    color = Color(0xFF36C9FF),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${settings.language} • ${settings.personality}",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }

            TextButton(
                onClick = onSettings
            ) {
                Text(
                    "SETTINGS",
                    color = Color(0xFF36C9FF)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),

            state = listState,

            contentPadding = PaddingValues(
                horizontal = 14.dp,
                vertical = 12.dp
            ),

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->

                val isUser = message.role == "user"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        if (isUser) Arrangement.End
                        else Arrangement.Start
                ) {

                    Surface(
                        color =
                            if (isUser) Color(0xFF087BCE)
                            else Color(0xFF17264A),

                        shape = RoundedCornerShape(18.dp),

                        modifier = Modifier.widthIn(
                            max = 310.dp
                        )
                    ) {

                        Text(
                            text = message.content.ifBlank {
                                if (isLoading && !isUser)
                                    "JACK is thinking..."
                                else ""
                            },

                            color = Color.White,

                            modifier = Modifier.padding(
                                horizontal = 15.dp,
                                vertical = 12.dp
                            ),

                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101A36))
                .padding(10.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            OutlinedTextField(
                value = input,

                onValueChange = {
                    input = it
                },

                modifier = Modifier.weight(1f),

                placeholder = {
                    Text("Message JACK AI...")
                },

                maxLines = 4,

                enabled = !isLoading,

                shape = RoundedCornerShape(24.dp)
            )

            Spacer(
                Modifier.width(8.dp)
            )

            Button(
                onClick = {
                    sendMessage()
                },

                enabled = input.isNotBlank() && !isLoading,

                shape = RoundedCornerShape(24.dp)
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
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        TextButton(
            onClick = onBack
        ) {
            Text("← Back")
        }

        Text(
            "JACK AI Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(
            Modifier.height(24.dp)
        )

        SettingCard {

            Text(
                "Appearance",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                Modifier.height(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column {
                    Text("Dark Theme")

                    Text(
                        if (settings.darkTheme)
                            "Enabled"
                        else
                            "Disabled",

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

        Spacer(
            Modifier.height(16.dp)
        )

        SettingCard {

            Text(
                "Language",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                Modifier.height(12.dp)
            )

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

        Spacer(
            Modifier.height(16.dp)
        )

        SettingCard {

            Text(
                "AI Personality",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                Modifier.height(12.dp)
            )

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

        Spacer(
            Modifier.height(24.dp)
        )

        Text(
            "Your settings are saved automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
fun SettingCard(
    content: @Composable ColumnScope.() -> Unit
) {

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
            onClick = {
                expanded = true
            },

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

            onDismissRequest = {
                expanded = false
            },

            modifier = Modifier.heightIn(
                max = 360.dp
            )
        ) {

            choices.forEach { choice ->

                DropdownMenuItem(
                    text = {
                        Text(choice)
                    },

                    onClick = {
                        onSelect(choice)
                        expanded = false
                    }
                )
            }
        }
    }
}
