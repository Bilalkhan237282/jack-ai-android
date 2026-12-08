
package com.jackai.assistant

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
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

    var input by remember(sessionId) {
        mutableStateOf("")
    }

    var loading by remember(sessionId) {
        mutableStateOf(false)
    }

    var errorMessage by remember(sessionId) {
        mutableStateOf("")
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val mainHandler = remember {
        Handler(Looper.getMainLooper())
    }

    fun saveCurrentChat() {
        val savedMessages = messages.filter {
            it.content.isNotBlank()
        }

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

        // Read the latest memory setting at send time.
        val memoryEnabled = store.isMemoryEnabled()

        // Only send memories when the feature is enabled.
        val approvedMemories = if (memoryEnabled) {
            store.loadMemories()
                .take(10)
                .map { it.text }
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
                        messages[assistantIndex] =
                            JackChatMessage(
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

        HorizontalDivider(
            color = Color(0xFF24345C)
        )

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
                placeholder = {
                    Text("Message JACK AI...")
                },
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
                    .background(
                        Color(0xFF087BFF),
                        CircleShape
                    )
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

            Text(
                text = message.content.ifBlank { "..." },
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
