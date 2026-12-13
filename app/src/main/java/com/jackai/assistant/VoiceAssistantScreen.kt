
package com.jackai.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.UUID

@Composable
fun VoiceAssistantScreen(
    settings: JackSettings,
    store: JackLocalDataStore,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }

    val sessionId = remember {
        "voice-" + UUID.randomUUID().toString()
    }

    val messages = remember {
        mutableStateListOf<JackChatMessage>()
    }

    var listening by remember { mutableStateOf(false) }
    var thinking by remember { mutableStateOf(false) }
    var speakReplies by remember { mutableStateOf(true) }
    var transcript by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Mic button dabakar baat karein.") }
    var ttsReady by remember { mutableStateOf(false) }

    var speechAvailable by remember {
        mutableStateOf(SpeechRecognizer.isRecognitionAvailable(context))
    }

    val tts = remember { mutableStateOf<TextToSpeech?>(null) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val speechIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                Locale.getDefault().toLanguageTag()
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                Locale.getDefault().toLanguageTag()
            )

            putExtra(
                RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE,
                false
            )
        }
    }

    fun askJack(text: String) {
        val clean = text.trim()
        if (clean.isBlank() || thinking) return

        transcript = clean
        answer = ""
        status = "JACK soch raha hai..."

        val memoryEnabled = store.isMemoryEnabled()

        val memories = if (memoryEnabled) {
            store.loadMemories().take(10).map { it.text }
        } else {
            emptyList()
        }

        val apiMessages = messages.toList() +
            JackChatMessage("user", clean)

        messages.add(JackChatMessage("user", clean))
        messages.add(JackChatMessage("assistant", ""))

        val assistantIndex = messages.lastIndex
        thinking = true

        JackChatApi.streamReply(
            messages = apiMessages,
            personality = settings.personality,
            smartMemoryEnabled = memoryEnabled,
            smartMemories = memories,

            onDelta = { delta ->
                handler.post {
                    if (assistantIndex < messages.size) {
                        val updated =
                            messages[assistantIndex].content + delta

                        messages[assistantIndex] =
                            messages[assistantIndex].copy(
                                content = updated
                            )

                        answer = updated
                    }
                }
            },

            onError = { error ->
                handler.post {
                    thinking = false
                    status = "Error: $error"
                    store.saveChat(sessionId, messages.toList())
                }
            },

            onComplete = {
                handler.post {
                    thinking = false

                    val reply = messages
                        .getOrNull(assistantIndex)
                        ?.content.orEmpty()

                    answer = reply
                    status = "JACK ready hai."

                    store.saveChat(sessionId, messages.toList())

                    if (speakReplies && ttsReady && reply.isNotBlank()) {
                        tts.value?.speak(
                            reply,
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "jack_reply"
                        )
                    }
                }
            }
        )
    }

    val askLatest = rememberUpdatedState<(String) -> Unit>(
        { spoken -> askJack(spoken) }
    )

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                try {
                    recognizer?.startListening(speechIntent)
                        ?: run {
                            status = "Speech recognition service available nahi hai."
                        }
                } catch (e: Exception) {
                    listening = false
                    status = "Mic start error: ${e.message}"
                }
            } else {
                listening = false
                status = "Microphone permission allow karein."
            }
        }

    // Text-to-Speech engine
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            handler.post {
                ttsReady = result == TextToSpeech.SUCCESS

                if (ttsReady) {
                    tts.value?.setSpeechRate(0.95f)
                }
            }
        }

        tts.value = engine

        onDispose {
            engine.stop()
            engine.shutdown()
            tts.value = null
            ttsReady = false
        }
    }

    // Improved Male/Female voice selection with language matching
    LaunchedEffect(settings.femaleMode, ttsReady) {
        if (!ttsReady) return@LaunchedEffect

        val engine = tts.value ?: return@LaunchedEffect

        try {
            val voices = engine.voices.orEmpty()
            val deviceLocale = Locale.getDefault()

            fun isFemale(name: String): Boolean {
                val n = name.lowercase(Locale.ROOT)

                return n.contains("female") ||
                    n.contains("woman") ||
                    n.contains("feminine") ||
                    n.contains("#female") ||
                    n.contains("-f-")
            }

            fun isMale(name: String): Boolean {
                val n = name.lowercase(Locale.ROOT)

                return !isFemale(n) && (
                    n.contains("#male") ||
                    n.contains("masculine") ||
                    n.contains("man_") ||
                    n.contains("-m-")
                )
            }

            val genderMatch = voices.filter { voice ->
                if (settings.femaleMode) {
                    isFemale(voice.name)
                } else {
                    isMale(voice.name)
                }
            }

            val selectedVoice =
                genderMatch.firstOrNull {
                    it.locale.language == deviceLocale.language
                } ?: genderMatch.firstOrNull()
                ?: voices.firstOrNull {
                    it.locale.language == deviceLocale.language
                }

            if (selectedVoice != null) {
                engine.voice = selectedVoice
                engine.setSpeechRate(0.95f)

                status = if (
                    settings.femaleMode && isFemale(selectedVoice.name)
                ) {
                    "Female voice selected. JACK ready hai."
                } else if (
                    !settings.femaleMode && isMale(selectedVoice.name)
                ) {
                    "Male voice selected. JACK ready hai."
                } else {
                    "Phone ki available default-language voice selected."
                }
            } else {
                status = "Phone ki default voice use ho rahi hai."
            }
        } catch (e: Exception) {
            status = "Phone ki default voice use ho rahi hai."
        }
    }

    // Speech recognition
    DisposableEffect(recognizer) {
        if (recognizer != null) {
            recognizer.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(params: Bundle?) {
                        listening = true
                        status = "Listening..."
                    }

                    override fun onBeginningOfSpeech() {
                        status = "Main sun raha hoon..."
                    }

                    override fun onRmsChanged(rmsdB: Float) {}

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        listening = false
                        status = "Aapki baat samajh raha hoon..."
                    }

                    override fun onError(error: Int) {
                        listening = false

                        status = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH ->
                                "Awaaz samajh nahi aayi. Dobara try karein."

                            SpeechRecognizer.ERROR_NETWORK ->
                                "Speech service ke network mein masla hai."

                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission allow karein."

                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Mic busy hai. Dobara try karein."

                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Koi awaaz nahi mili. Dobara bolain."

                            else ->
                                "Speech error ($error). Dobara try karein."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        listening = false

                        val spoken = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()

                        if (!spoken.isNullOrBlank()) {
                            askLatest.value(spoken)
                        } else {
                            status = "Kuch sunai nahi diya."
                        }
                    }

                    override fun onPartialResults(results: Bundle?) {
                        val partial = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()

                        if (!partial.isNullOrBlank()) {
                            transcript = partial
                        }
                    }

                    override fun onEvent(
                        eventType: Int,
                        params: Bundle?
                    ) {}
                }
            )
        }

        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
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
            .padding(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Text(
                "JACK VOICE",
                color = Color(0xFF36C9FF),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(25.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(155.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFF36C9FF),
                                Color(0xFF087BFF),
                                Color(0xFF10265B)
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (listening) Icons.Default.Stop
                    else Icons.Default.Mic,
                    contentDescription = "Microphone",
                    tint = Color.White,
                    modifier = Modifier.size(65.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                when {
                    thinking -> "JACK soch raha hai..."
                    listening -> "Listening..."
                    else -> "Hello, I am JACK"
                },
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                status,
                color = Color.LightGray,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    if (listening) {
                        recognizer?.stopListening()
                    } else if (!thinking) {
                        if (recognizer == null) {
                            speechAvailable = false
                            status = "Phone mein speech recognition service nahi mili. Google app update/check karein."
                        } else if (
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            try {
                                transcript = ""
                                listening = true
                                status = "Listening..."
                                recognizer.startListening(speechIntent)
                            } catch (e: Exception) {
                                listening = false
                                status = "Mic start nahi ho saka: ${e.message}"
                            }
                        } else {
                            permissionLauncher.launch(
                                Manifest.permission.RECORD_AUDIO
                            )
                        }
                    }
                },
                enabled = !thinking,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF087BFF),
                    disabledContainerColor = Color(0xFF52627E)
                ),
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(
                    if (listening) Icons.Default.Stop
                    else Icons.Default.Mic,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    if (listening) "STOP LISTENING"
                    else "TAP TO SPEAK"
                )
            }

            if (!speechAvailable) {
                Spacer(Modifier.height(8.dp))

                Text(
                    "Speech recognition service unavailable hai.",
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF142344)
            )
        ) {
            Column(Modifier.padding(15.dp)) {
                Text(
                    "YOU SAID",
                    color = Color(0xFF36C9FF),
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    transcript.ifBlank {
                        "Aapki voice yahan show hogi."
                    },
                    color = Color.White
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFF33466E))
                Spacer(Modifier.height(12.dp))

                Text(
                    "JACK'S REPLY",
                    color = Color(0xFF36C9FF),
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    answer.ifBlank {
                        "JACK ka jawab yahan show hoga."
                    },
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Speak JACK's replies",
                color = Color.White
            )

            Switch(
                checked = speakReplies,
                onCheckedChange = { speakReplies = it }
            )
        }

        Text(
            "Speech recognition aur voice reply phone ki available services use karte hain.",
            color = Color(0xFF9EABC8),
            fontSize = 11.sp
        )
    }
}
