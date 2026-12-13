
package com.jackai.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class JackSavedMemory(
    val id: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class JackChatSession(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<JackChatMessage>
)

class JackLocalDataStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "jack_ai_local_data",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_MEMORY_ENABLED = "memory_enabled"
        private const val KEY_MEMORIES = "saved_memories"
        private const val KEY_CHATS = "saved_chats"
        private const val MAX_MEMORIES = 50
        private const val MAX_MEMORY_LENGTH = 300
    }

    fun isMemoryEnabled(): Boolean {
        return prefs.getBoolean(KEY_MEMORY_ENABLED, false)
    }

    fun setMemoryEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_MEMORY_ENABLED, enabled)
            .apply()
    }

    fun loadMemories(): List<JackSavedMemory> {
        val raw = prefs.getString(KEY_MEMORIES, null) ?: return emptyList()

        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<JackSavedMemory>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val text = item.optString("text").trim()

                if (id.isNotBlank() && text.isNotBlank()) {
                    result.add(
                        JackSavedMemory(
                            id = id,
                            text = text.take(MAX_MEMORY_LENGTH),
                            createdAt = item.optLong(
                                "createdAt",
                                System.currentTimeMillis()
                            )
                        )
                    )
                }
            }

            result.takeLast(MAX_MEMORIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addMemory(text: String): Boolean {
        val cleaned = text.trim().take(MAX_MEMORY_LENGTH)

        if (cleaned.isBlank()) return false
        if (looksSensitive(cleaned)) return false

        val memories = loadMemories().toMutableList()

        val duplicate = memories.any {
            it.text.equals(cleaned, ignoreCase = true)
        }

        if (duplicate) return false

        memories.add(
            JackSavedMemory(
                id = "memory_${System.currentTimeMillis()}",
                text = cleaned
            )
        )

        saveMemories(memories.takeLast(MAX_MEMORIES))
        return true
    }

    fun deleteMemory(id: String) {
        val updated = loadMemories().filterNot { it.id == id }
        saveMemories(updated)
    }

    fun clearMemories() {
        prefs.edit()
            .remove(KEY_MEMORIES)
            .apply()
    }

    private fun saveMemories(memories: List<JackSavedMemory>) {
        val array = JSONArray()

        memories.takeLast(MAX_MEMORIES).forEach { memory ->
            array.put(
                JSONObject()
                    .put("id", memory.id)
                    .put("text", memory.text.take(MAX_MEMORY_LENGTH))
                    .put("createdAt", memory.createdAt)
            )
        }

        prefs.edit()
            .putString(KEY_MEMORIES, array.toString())
            .apply()
    }

    private fun looksSensitive(text: String): Boolean {
        val value = text.lowercase()

        val sensitivePatterns = listOf(
            Regex("""\b\d{13}\b"""),
            Regex("""\b\d{16}\b"""),
            Regex("""\b\d{4}[- ]?\d{4}[- ]?\d{4}[- ]?\d{4}\b"""),
            Regex("""\b03\d{9}\b"""),
            Regex("""\b\d{4,8}\b""")
        )

        val sensitiveWords = listOf(
            "password",
            "passcode",
            "pin code",
            "otp",
            "one time password",
            "api key",
            "secret key",
            "credit card",
            "debit card",
            "bank account",
            "my cnic",
            "identity card",
            "home address"
        )

        if (sensitiveWords.any { value.contains(it) }) return true
        if (sensitivePatterns.any { it.containsMatchIn(value) }) return true

        return false
    }

    fun saveChat(
        id: String,
        messages: List<JackChatMessage>
    ) {
        val chats = loadChats().toMutableList()

        val title = messages.firstOrNull {
            it.role == "user"
        }?.content
            ?.replace("\n", " ")
            ?.take(50)
            ?.ifBlank { "New Chat" }
            ?: "New Chat"

        val session = JackChatSession(
            id = id,
            title = title,
            updatedAt = System.currentTimeMillis(),
            messages = messages
        )

        val existingIndex = chats.indexOfFirst { it.id == id }

        if (existingIndex >= 0) {
            chats[existingIndex] = session
        } else {
            chats.add(session)
        }

        saveChats(chats)
    }

    fun loadChats(): List<JackChatSession> {
        val raw = prefs.getString(KEY_CHATS, null) ?: return emptyList()

        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<JackChatSession>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val title = item.optString("title", "Chat")
                val updatedAt = item.optLong("updatedAt", 0L)
                val messageArray = item.optJSONArray("messages")
                    ?: JSONArray()

                val messages = mutableListOf<JackChatMessage>()

                for (j in 0 until messageArray.length()) {
                    val message = messageArray.optJSONObject(j) ?: continue
                    messages.add(
                        JackChatMessage(
                            role = message.optString("role"),
                            content = message.optString("content")
                        )
                    )
                }

                if (id.isNotBlank()) {
                    result.add(
                        JackChatSession(
                            id = id,
                            title = title,
                            updatedAt = updatedAt,
                            messages = messages
                        )
                    )
                }
            }

            result.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadChat(id: String): List<JackChatMessage> {
        return loadChats()
            .firstOrNull { it.id == id }
            ?.messages
            ?: emptyList()
    }

    fun deleteChat(id: String) {
        saveChats(loadChats().filterNot { it.id == id })
    }

    fun clearChats() {
        prefs.edit()
            .remove(KEY_CHATS)
            .apply()
    }

    private fun saveChats(chats: List<JackChatSession>) {
        val array = JSONArray()

        chats.sortedByDescending { it.updatedAt }
            .take(100)
            .forEach { session ->
                val messageArray = JSONArray()

                session.messages.forEach { message ->
                    messageArray.put(
                        JSONObject()
                            .put("role", message.role)
                            .put("content", message.content)
                    )
                }

                array.put(
                    JSONObject()
                        .put("id", session.id)
                        .put("title", session.title)
                        .put("updatedAt", session.updatedAt)
                        .put("messages", messageArray)
                )
            }

        prefs.edit()
            .putString(KEY_CHATS, array.toString())
            .apply()
    }
}
