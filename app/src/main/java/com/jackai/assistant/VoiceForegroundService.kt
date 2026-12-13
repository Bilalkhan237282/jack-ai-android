
package com.jackai.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import java.util.Locale
import java.util.UUID

class VoiceForegroundService : Service() {

    companion object {
        const val ACTION_START = "com.jackai.assistant.START_VOICE"
        const val ACTION_STOP = "com.jackai.assistant.STOP_VOICE"
        const val ACTION_STATE_CHANGED = "com.jackai.assistant.VOICE_STATE_CHANGED"

        const val EXTRA_ACTIVE = "voice_active"
        const val EXTRA_STATUS = "voice_status"
        const val EXTRA_LANGUAGE = "voice_language"
        const val EXTRA_PERSONALITY = "voice_personality"

        private const val CHANNEL_ID = "jack_background_voice"
        private const val NOTIFICATION_ID = 701
        private const val MAX_RETRIES = 5
    }

    private val handler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    private var ttsReady = false
    private var isListening = false
    private var isSpeaking = false
    private var isStopped = false
    private var thinking = false

    private var retryCount = 0
    private var retryScheduled = false
    private var restartScheduled = false

    private var replyLanguage = "Auto"
    private var personality = "Friendly"

    private val messages = mutableListOf<JackChatMessage>()
    private val sessionId = "background-" + UUID.randomUUID()

    private lateinit var store: JackLocalDataStore

    override fun onCreate() {
        super.onCreate()

        store = JackLocalDataStore(applicationContext)

        createNotificationChannel()
        initializeTts()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {
            ACTION_STOP -> {
                stopVoiceService()
                return START_NOT_STICKY
            }

            ACTION_START, null -> {
                if (
                    checkSelfPermission(
                        android.Manifest.permission.RECORD_AUDIO
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    sendState(
                        false,
                        "Microphone permission missing"
                    )
                    stopSelf()
                    return START_NOT_STICKY
                }

                replyLanguage =
                    intent?.getStringExtra(EXTRA_LANGUAGE) ?: replyLanguage

                personality =
                    intent?.getStringExtra(EXTRA_PERSONALITY) ?: personality

                applyTtsLanguage()

                isStopped = false

                startVoiceForeground()

                sendState(
                    true,
                    "Background voice start ho gayi."
                )

                startRecognition()
            }
        }

        return START_NOT_STICKY
    }

    private fun sendState(
        active: Boolean,
        message: String
    ) {
        sendBroadcast(
            Intent(ACTION_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(EXTRA_ACTIVE, active)
                .putExtra(EXTRA_STATUS, message)
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JACK Background Voice",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "JACK background voice status"
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        message: String
    ): Notification {

        val stopIntent =
            Intent(this, VoiceForegroundService::class.java).apply {
                action = ACTION_STOP
            }

        val stopPendingIntent = PendingIntent.getService(
            this,
            702,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("JACK voice is active")
            .setContentText(message)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop",
                stopPendingIntent
            )
            .build()
    }

    private fun startVoiceForeground() {
        val notification = buildNotification(
            "Background listening is on. Tap Stop to turn it off."
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(
                NOTIFICATION_ID,
                notification
            )
        }
    }

    private fun updateNotificationText(
        message: String
    ) {
        getSystemService(NotificationManager::class.java)
            .notify(
                NOTIFICATION_ID,
                buildNotification(message)
            )

        sendState(true, message)
    }

    private fun initializeTts() {
        tts = TextToSpeech(applicationContext) { result ->

            ttsReady = result == TextToSpeech.SUCCESS

            if (ttsReady) {
                applyTtsLanguage()

                tts?.setSpeechRate(0.95f)

                tts?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {

                        override fun onStart(
                            utteranceId: String?
                        ) {
                            isSpeaking = true
                        }

                        override fun onDone(
                            utteranceId: String?
                        ) {
                            handler.post {
                                isSpeaking = false
                                restartListening()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(
                            utteranceId: String?
                        ) {
                            handler.post {
                                isSpeaking = false
                                restartListening()
                            }
                        }

                        override fun onError(
                            utteranceId: String?,
                            errorCode: Int
                        ) {
                            handler.post {
                                isSpeaking = false
                                restartListening()
                            }
                        }
                    }
                )
            }
        }
    }

    private fun applyTtsLanguage() {
        val engine = tts ?: return

        try {
            val result = engine.setLanguage(
                JackChatApi.ttsLocaleFor(replyLanguage)
            )

            if (
                result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.language = Locale.getDefault()
            }
        } catch (_: Exception) {
            try {
                engine.language = Locale.getDefault()
            } catch (_: Exception) {
                // Device TTS language unavailable.
            }
        }
    }

    private fun startRecognition() {
        if (
            isStopped ||
            isListening ||
            isSpeaking ||
            thinking
        ) {
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            updateNotificationText(
                "Speech recognition unavailable"
            )
            scheduleRetry()
            return
        }

        if (
            checkSelfPermission(
                android.Manifest.permission.RECORD_AUDIO
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            stopVoiceService()
            return
        }

        try {
            recognizer?.destroy()

            recognizer = SpeechRecognizer.createSpeechRecognizer(this)

            recognizer?.setRecognitionListener(
                object : RecognitionListener {

                    override fun onReadyForSpeech(
                        params: android.os.Bundle?
                    ) {
                        isListening = true
                        retryScheduled = false

                        updateNotificationText(
                            "Listening for your voice"
                        )
                    }

                    override fun onBeginningOfSpeech() {
                        updateNotificationText(
                            "JACK is listening"
                        )
                    }

                    override fun onRmsChanged(
                        rmsdB: Float
                    ) {}

                    override fun onBufferReceived(
                        buffer: ByteArray?
                    ) {}

                    override fun onEndOfSpeech() {
                        isListening = false

                        updateNotificationText(
                            "Processing your words"
                        )
                    }

                    override fun onError(error: Int) {
                        isListening = false

                        if (
                            !isStopped &&
                            !thinking &&
                            !isSpeaking
                        ) {
                            scheduleRetry()
                        }
                    }

                    override fun onResults(
                        results: android.os.Bundle?
                    ) {
                        isListening = false

                        val spoken = results
                            ?.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            )
                            ?.firstOrNull()
                            ?.trim()

                        if (!spoken.isNullOrBlank()) {
                            retryCount = 0
                            askJack(spoken)
                        } else {
                            scheduleRetry()
                        }
                    }

                    override fun onPartialResults(
                        results: android.os.Bundle?
                    ) {}

                    override fun onEvent(
                        eventType: Int,
                        params: android.os.Bundle?
                    ) {}
                }
            )

            val speechIntent =
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE,
                        JackChatApi.speechLocaleFor(replyLanguage)
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_MAX_RESULTS,
                        1
                    )

                    putExtra(
                        RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                        false
                    )
                }

            recognizer?.startListening(speechIntent)

        } catch (_: Exception) {
            isListening = false
            scheduleRetry()
        }
    }

    private fun scheduleRetry() {
        if (
            isStopped ||
            thinking ||
            isSpeaking ||
            retryScheduled
        ) {
            return
        }

        if (retryCount >= MAX_RETRIES) {
            updateNotificationText(
                "Listening paused. Open JACK and restart voice."
            )
            return
        }

        retryScheduled = true
        retryCount++

        val delay = (
            1000L shl (retryCount - 1)
        ).coerceAtMost(16000L)

        updateNotificationText(
            "Reconnecting voice service (attempt $retryCount/$MAX_RETRIES)"
        )

        handler.postDelayed(
            {
                retryScheduled = false

                if (
                    !isStopped &&
                    !thinking &&
                    !isSpeaking
                ) {
                    startRecognition()
                }
            },
            delay
        )
    }

    private fun askJack(spoken: String) {
        if (
            isStopped ||
            thinking ||
            spoken.isBlank()
        ) {
            return
        }

        thinking = true

        updateNotificationText(
            "JACK is preparing a reply"
        )

        val memoryEnabled = store.isMemoryEnabled()

        val memories = if (memoryEnabled) {
            store.loadMemories()
                .take(10)
                .map { it.text }
        } else {
            emptyList()
        }

        val requestMessages =
            messages.toList() + JackChatMessage("user", spoken)

        messages.add(
            JackChatMessage("user", spoken)
        )

        messages.add(
            JackChatMessage("assistant", "")
        )

        val assistantIndex = messages.lastIndex
        val replyBuilder = StringBuilder()

        JackChatApi.streamReply(
            messages = requestMessages,
            personality = personality,
            replyLanguage = replyLanguage,
            smartMemoryEnabled = memoryEnabled,
            smartMemories = memories,

            onDelta = { delta ->
                synchronized(replyBuilder) {
                    replyBuilder.append(delta)
                }
            },

            onError = {
                handler.post {
                    if (isStopped) return@post

                    thinking = false

                    messages[assistantIndex] = JackChatMessage(
                        "assistant",
                        "Sorry, I could not get a reply. Please try again."
                    )

                    store.saveChat(
                        sessionId,
                        messages.toList()
                    )

                    updateNotificationText(
                        "JACK could not reply"
                    )

                    restartListening()
                }
            },

            onComplete = {
                handler.post {
                    if (isStopped) return@post

                    thinking = false

                    val reply = synchronized(replyBuilder) {
                        replyBuilder.toString()
                    }

                    messages[assistantIndex] =
                        JackChatMessage("assistant", reply)

                    store.saveChat(
                        sessionId,
                        messages.toList()
                    )

                    if (reply.isNotBlank() && ttsReady) {
                        isSpeaking = true

                        updateNotificationText(
                            "JACK is speaking"
                        )

                        tts?.speak(
                            reply,
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "jack-" + System.currentTimeMillis()
                        )
                    } else {
                        restartListening()
                    }
                }
            }
        )
    }

    private fun restartListening() {
        if (
            isStopped ||
            thinking ||
            isSpeaking ||
            restartScheduled
        ) {
            return
        }

        restartScheduled = true

        handler.postDelayed(
            {
                restartScheduled = false

                if (
                    !isStopped &&
                    !thinking &&
                    !isSpeaking
                ) {
                    startRecognition()
                }
            },
            700
        )
    }

    private fun stopVoiceService() {
        if (isStopped) {
            stopSelf()
            return
        }

        isStopped = true
        isListening = false
        thinking = false
        retryScheduled = false
        restartScheduled = false

        handler.removeCallbacksAndMessages(null)

        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }

        recognizer = null

        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }

        tts = null
        ttsReady = false

        sendState(
            false,
            "Background voice band kar di gayi."
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
    }

    override fun onDestroy() {
        isStopped = true

        handler.removeCallbacksAndMessages(null)

        try {
            recognizer?.cancel()
            recognizer?.destroy()
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }

        recognizer = null
        tts = null

        sendState(
            false,
            "Background voice inactive hai."
        )

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
