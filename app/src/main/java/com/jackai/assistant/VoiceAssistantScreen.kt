
package com.jackai.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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

    val sessionId = remember { "voice-" + UUID.randomUUID() }
    val messages = remember { mutableStateListOf<JackChatMessage>() }

    var listening by remember { mutableStateOf(false) }
    var thinking by remember { mutableStateOf(false) }
    var speakReplies by remember { mutableStateOf(true) }
    var backgroundVoiceActive by remember { mutableStateOf(false) }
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
        } else null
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
        } else emptyList()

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
                        val updated = messages[assistantIndex].content + delta
                        messages[assistantIndex] =
                            messages[assistantIndex].copy(content = updated)
                        answer = updated
                    }
                }
            },
            onError = { error ->
                handler.post {
                    thinking = false
                    status = "Error: $error"
                    messages[assistantIndex] = JackChatMessage(
                        "assistant",
                        "Sorry, reply nahi mil saka. Dobara try karein."
                    )
                    answer = messages[assistantIndex].content
                    store.saveChat(sessionId, messages.toList())
                }
            },
            onComplete = {
                handler.post {
                    thinking = false
                    val reply = messages.getOrNull(assistantIndex)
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

    val askLatest = rememberUpdatedState<(String) -> Unit> {
        spoken -> askJack(spoken)
    }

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

    val backgroundPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val micGranted =
                permissions[Manifest.permission.RECORD_AUDIO] == true ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

            val notificationGranted =
                Build.VERSION.SDK_INT < 33 ||
                    permissions[Manifest.permission.POST_NOTIFICATIONS] == true ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

            if (micGranted && notificationGranted) {
                val startIntent = Intent(
                    context,
                    VoiceForegroundService::class.java
                ).apply {
                    action = VoiceForegroundService.ACTION_START
                }

                ContextCompat.startForegroundService(context, startIntent)
                backgroundVoiceActive = true
                status = "Background voice start ho gayi."
            } else {
                backgroundVoiceActive = false
                status = "Background voice ke liye microphone aur notification permission zaroori hain."
            }
        }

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
                if (settings.femaleMode) isFemale(voice.name)
                else isMale(voice.name)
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
                status = "JACK voice ready hai."
            } else {
                status = "Phone ki default voice use ho rahi hai."
            }
        } catch (_: Exception) {
            status = "Phone ki default voice use ho rahi hai."
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(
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
                        else -> "Speech error ($error). Dobara try karein."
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

                    if (!partial.isNullOrBlank()) transcript = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            }
        )

        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
        }
    }

    fun startBackgroundVoice() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)

        if (Build.VERSION.SDK_INT >= 33) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(
                context,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            val startIntent = Intent(
                context,
                VoiceForegroundService::class.java
            ).apply {
                action = VoiceForegroundService.ACTION_START
            }

            ContextCompat.startForegroundService(context, startIntent)
            backgroundVoiceActive = true
            status = "Background voice start ho gayi."
        } else {
            backgroundPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    fun stopBackgroundVoice() {
        val stopIntent = Intent(
            context,
            VoiceForegroundService::class.java
        ).apply {
            action = VoiceForegroundService.ACTION_STOP
        }

        context.startService(stopIntent)
        backgroundVoiceActive = false
        status = "Background voice band kar di gayi."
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
        Row(verticalAlignment = Alignment.CenterVertically) {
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

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(145.dp)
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
                    if (listening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Microphone",
                    tint = Color.White,
                    modifier = Modifier.size(65.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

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

            Spacer(Modifier.height(8.dp))

            Text(
                status,
                color = Color.LightGray,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (listening) {
                        recognizer?.stopListening()
                    } else if (!thinking) {
                        if (recognizer == null) {
                            speechAvailable = false
                            status = "Phone mein speech recognition service nahi mili."
                        } else if (
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            try {
                                transcript = ""
                                listening = true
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
                    containerColor = Color(0xFF087BFF)
                ),
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(
                    if (listening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(if (listening) "STOP LISTENING" else "TAP TO SPEAK")
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    if (backgroundVoiceActive) stopBackgroundVoice()
                    else startBackgroundVoice()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (backgroundVoiceActive)
                        Color(0xFFB3261E) else Color(0xFF087B65)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    if (backgroundVoiceActive)
                        "STOP BACKGROUND VOICE"
                    else
                        "START BACKGROUND VOICE"
                )
            }

            Text(
                "Background mode mein notification nazar aayegi. Notification se bhi Stop kar sakte hain.",
                color = Color(0xFF9EABC8),
                fontSize = 11.sp
            )

            if (!speechAvailable) {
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
                    transcript.ifBlank { "Aapki voice yahan show hogi." },
                    color = Color.White
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF33466E))
                Spacer(Modifier.height(10.dp))

                Text(
                    "JACK'S REPLY",
                    color = Color(0xFF36C9FF),
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    answer.ifBlank { "JACK ka jawab yahan show hoga." },
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Speak JACK's replies", color = Color.White)
            Switch(
                checked = speakReplies,
                onCheckedChange = { speakReplies = it }
            )
        }

        Text(
            "Voice recognition phone ki available speech service use karti hai.",
            color = Color(0xFF9EABC8),
            fontSize = 11.sp
        )
    }
}
