
package com.jackai.assistant

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    settings: JackSettings,
    store: JackLocalDataStore,
    sessionId: String,
    onSettings: () -> Unit,
    onHistory: () -> Unit,
    onNewChat: () -> Unit
) {
    val messages = remember(sessionId) {
        mutableStateListOf<JackChatMessage>().apply {
            addAll(store.loadChat(sessionId))
        }
    }

    var input by remember(sessionId) { mutableStateOf("") }
    var loading by remember(sessionId) { mutableStateOf(false) }
    var errorMessage by remember(sessionId) { mutableStateOf("") }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun saveCurrentChat() {
        val savedMessages = messages.filter { it.content.isNotBlank() }
        if (savedMessages.isNotEmpty()) {
            store.saveChat(sessionId, savedMessages)
        }
    }

    fun sendMessage() {
        val userText = input.trim()
        if (userText.isEmpty() || loading) return

        errorMessage = ""
        input = ""

        val historyForApi = messages.toList() +
            JackChatMessage("user", userText)

        messages.add(JackChatMessage("user", userText))
        messages.add(JackChatMessage("assistant", ""))

        saveCurrentChat()

        val assistantIndex = messages.lastIndex
        loading = true

        val memoryEnabled = store.isMemoryEnabled()

        val approvedMemories = if (memoryEnabled) {
            store.loadMemories().take(10).map { it.text }
        } else {
            emptyList()
        }

        scope.launch {
            listState.animateScrollToItem(messages.lastIndex)
        }

        JackChatApi.streamReply(
            messages = historyForApi,
            personality = settings.personality,
            smartMemoryEnabled = memoryEnabled,
            smartMemories = approvedMemories,

            onDelta = { delta ->
                mainHandler.post {
                    if (assistantIndex < messages.size) {
                        val old = messages[assistantIndex]
                        messages[assistantIndex] = old.copy(
                            content = old.content + delta
                        )
                        saveCurrentChat()
                    }
                }
            },

            onError = { error ->
                mainHandler.post {
                    errorMessage = error
                    loading = false

                    if (
                        assistantIndex < messages.size &&
                        messages[assistantIndex].content.isBlank()
                    ) {
                        messages[assistantIndex] = JackChatMessage(
                            "assistant",
                            "Reply nahi aa saka. Dobara try karo."
                        )
                    }

                    saveCurrentChat()
                }
            },

            onComplete = {
                mainHandler.post {
                    loading = false
                    saveCurrentChat()
                }
            }
        )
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
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            JackOrb(size = 40)

            Spacer(Modifier.width(9.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "JACK AI",
                    color = Color(0xFF36C9FF),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    settings.personality,
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
            }

            TextButton(onClick = onHistory) {
                Text("HISTORY", color = Color(0xFF36C9FF))
            }

            TextButton(
                onClick = onNewChat,
                enabled = !loading
            ) {
                Text("NEW", color = Color(0xFF36C9FF))
            }

            TextButton(onClick = onSettings) {
                Text("SETTINGS", color = Color(0xFF36C9FF))
            }
        }

        HorizontalDivider(color = Color(0xFF24345C))

        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                JackOrb(size = 112)

                Spacer(Modifier.height(22.dp))

                Text(
                    "Hello! I am JACK AI",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Aaj main aapki kya help kar sakta hoon?",
                    color = Color.LightGray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                state = listState,
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(messages) { _, message ->
                    MessageBubble(message)
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = Color(0xFFFF8A80),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (loading) {
            Row(
                modifier = Modifier.padding(
                    start = 18.dp,
                    bottom = 8.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF36C9FF)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    "JACK soch raha hai...",
                    color = Color.LightGray
                )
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
                placeholder = { Text("Message JACK AI...") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                enabled = !loading,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { sendMessage() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFF36C9FF),
                    unfocusedBorderColor = Color(0xFF425276),
                    cursorColor = Color(0xFF36C9FF)
                )
            )

            Spacer(Modifier.width(8.dp))

            IconButton(
                onClick = { sendMessage() },
                enabled = input.isNotBlank() && !loading,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFF087BFF), CircleShape)
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Send",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: JackChatMessage) {
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Surface(
            color = if (isUser) {
                Color(0xFF075CB8)
            } else {
                Color(0xFF17264A)
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            if (message.content.isBlank()) {
                Text(
                    "...",
                    color = Color.White,
                    modifier = Modifier.padding(15.dp)
                )
            } else {
                MarkdownMessage(
                    text = message.content,
                    modifier = Modifier.padding(
                        horizontal = 15.dp,
                        vertical = 12.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun MarkdownMessage(
    text: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        val lines = text.split("\n")
        var index = 0

        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trim()

            if (trimmed.startsWith("```")) {
                index++

                val codeLines = mutableListOf<String>()

                while (
                    index < lines.size &&
                    !lines[index].trim().startsWith("```")
                ) {
                    codeLines.add(lines[index])
                    index++
                }

                if (index < lines.size) index++

                CodeBlockView(codeLines.joinToString("\n"))
                Spacer(Modifier.height(8.dp))
                continue
            }

            when {
                trimmed.isBlank() -> {
                    Spacer(Modifier.height(5.dp))
                }

                trimmed.startsWith("### ") -> {
                    MarkdownText(
                        trimmed.removePrefix("### "),
                        fontSize = 16,
                        bold = true
                    )
                }

                trimmed.startsWith("## ") -> {
                    MarkdownText(
                        trimmed.removePrefix("## "),
                        fontSize = 18,
                        bold = true
                    )
                }

                trimmed.startsWith("# ") -> {
                    MarkdownText(
                        trimmed.removePrefix("# "),
                        fontSize = 21,
                        bold = true
                    )
                }

                trimmed.startsWith("> ") -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .background(Color(0xFF36C9FF))
                        )

                        Spacer(Modifier.width(8.dp))

                        MarkdownText(
                            trimmed.removePrefix("> "),
                            italic = true,
                            color = Color(0xFFB9DDF5)
                        )
                    }
                }

                trimmed.startsWith("- ") ||
                trimmed.startsWith("* ") ||
                trimmed.startsWith("• ") -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            "•",
                            color = Color(0xFF36C9FF),
                            fontSize = 16.sp
                        )

                        Spacer(Modifier.width(8.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            MarkdownText(
                                trimmed.drop(2)
                            )
                        }
                    }
                }

                Regex("""^\d+[.)]\s+""").containsMatchIn(trimmed) -> {
                    val number = Regex("""^\d+[.)]""")
                        .find(trimmed)?.value ?: "1."

                    val content = trimmed.removePrefix(number).trim()

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            number,
                            color = Color(0xFF36C9FF),
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.width(8.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            MarkdownText(content)
                        }
                    }
                }

                else -> {
                    MarkdownText(trimmed)
                }
            }

            index++
        }
    }
}

@Composable
private fun MarkdownText(
    text: String,
    fontSize: Int = 15,
    bold: Boolean = false,
    italic: Boolean = false,
    color: Color = Color.White
) {
    val pattern = Regex("""(\*\*.+?\*\*|\*.+?\*|`[^`]+`)""")

    val annotated = remember(text, bold, italic, color) {
        androidx.compose.ui.text.buildAnnotatedString {
            var lastIndex = 0

            pattern.findAll(text).forEach { match ->
                append(text.substring(lastIndex, match.range.first))

                val token = match.value

                when {
                    token.startsWith("**") && token.endsWith("**") -> {
                        withStyle(
                            SpanStyle(fontWeight = FontWeight.Bold)
                        ) {
                            append(token.removeSurrounding("**"))
                        }
                    }

                    token.startsWith("*") && token.endsWith("*") -> {
                        withStyle(
                            SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                        ) {
                            append(token.removeSurrounding("*"))
                        }
                    }

                    token.startsWith("`") && token.endsWith("`") -> {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFF70D9FF),
                                background = Color(0xFF0A1730),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        ) {
                            append(token.removeSurrounding("`"))
                        }
                    }
                }

                lastIndex = match.range.last + 1
            }

            append(text.substring(lastIndex))
        }
    }

    Text(
        text = annotated,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (italic) {
            androidx.compose.ui.text.font.FontStyle.Italic
        } else {
            androidx.compose.ui.text.font.FontStyle.Normal
        },
        lineHeight = (fontSize + 7).sp
    )
}

@Composable
private fun CodeBlockView(code: String) {
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color(0xFF080F20),
                RoundedCornerShape(10.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CODE",
                color = Color(0xFF36C9FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.weight(1f))

            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                }
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy code",
                    tint = Color(0xFF36C9FF),
                    modifier = Modifier.size(15.dp)
                )

                Spacer(Modifier.width(5.dp))

                Text(
                    "COPY",
                    color = Color(0xFF36C9FF),
                    fontSize = 11.sp
                )
            }
        }

        SelectionContainer {
            Text(
                text = code,
                color = Color(0xFFE1F4FF),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 5.dp)
            )
        }
    }
}

@Composable
fun JackOrb(size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF087BFF),
                        Color(0xFF19D9FF)
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "J",
            color = Color.White,
            fontSize = (size * 0.52f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
