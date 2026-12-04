
package com.jackai.assistant

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class JackChatMessage(
    val role: String,
    val content: String
)

object JackChatApi {

    private const val ENDPOINT =
        "https://jack-ai-1.ai.studio/api/chat/stream"

    fun streamReply(
        messages: List<JackChatMessage>,
        personality: String = "Friendly",
        onDelta: (String) -> Unit,
        onError: (String) -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        Thread {
            var connection: HttpURLConnection? = null

            try {
                val messageArray = JSONArray()

                messages.forEach { message ->
                    messageArray.put(
                        JSONObject()
                            .put("role", message.role)
                            .put("content", message.content)
                    )
                }

                val body = JSONObject()
                    .put("messages", messageArray)
                    .put("smartMemoryEnabled", false)
                    .put("replyLanguage", "auto")
                    .put("uiLanguage", "en")
                    .put("thinkingDepth", "medium")
                    .put("voiceMode", false)
                    .put(
                        "customInstructions",
                        """
                        You are JACK AI.
                        Reply in natural Roman Urdu or English,
                        matching the user's language.
                        Never use Urdu script.
                        Personality: $personality.
                        Be helpful, clear and friendly.
                        """.trimIndent()
                    )

                connection =
                    (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 20000
                        readTimeout = 120000
                        doOutput = true
                        setRequestProperty(
                            "Content-Type",
                            "application/json; charset=utf-8"
                        )
                        setRequestProperty(
                            "Accept",
                            "text/event-stream"
                        )
                    }

                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                    output.flush()
                }

                val status = connection.responseCode

                if (status !in 200..299) {
                    val errorText = connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        .orEmpty()

                    throw Exception(
                        "Server error ($status): $errorText"
                    )
                }

                connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { reader ->
                        var line: String?

                        while (reader.readLine().also { line = it } != null) {
                            val currentLine = line ?: continue

                            if (!currentLine.startsWith("data:")) {
                                continue
                            }

                            val jsonText =
                                currentLine.removePrefix("data:").trim()

                            if (jsonText.isEmpty()) continue

                            val event = JSONObject(jsonText)
                            val type = event.optString("type")

                            when (type) {
                                "delta" -> {
                                    val text = event.optString("text")
                                    if (text.isNotEmpty()) {
                                        onDelta(text)
                                    }
                                }

                                "error" -> {
                                    throw Exception(
                                        event.optString(
                                            "message",
                                            "Unknown server error"
                                        )
                                    )
                                }

                                "done" -> {
                                    onComplete()
                                    return@Thread
                                }
                            }
                        }
                    }

                onComplete()

            } catch (e: Exception) {
                onError(e.message ?: "Connection failed")
            } finally {
                connection?.disconnect()
            }
        }.start()
    }
}
