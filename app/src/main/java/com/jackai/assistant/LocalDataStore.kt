package com.jackai.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class JackChatSession(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<JackChatMessage>
)

data class JackSavedMemory(
    val id: String,
    val text: String,
    val savedAt: Long
)

class JackLocalDataStore(context: Context) {
    private val prefs = context.getSharedPreferences("jack_v5_local_data", Context.MODE_PRIVATE)

    @Synchronized
    fun saveChat(id: String, messages: List<JackChatMessage>) {
        if (messages.isEmpty()) return
        val chats = readChats()
        val firstUserText = messages.firstOrNull { it.role == "user" }?.content.orEmpty()
        val title = firstUserText.replace("\n", " ").take(42).ifBlank { "New chat" }
        val session = JSONObject()
            .put("id", id)
            .put("title", title)
            .put("updatedAt", System.currentTimeMillis())
            .put("messages", JSONArray().apply {
                messages.forEach { message ->
                    put(JSONObject().put("role", message.role).put("content", message.content))
                }
            })
        chats.put(id, session)
        prefs.edit().putString(KEY_CHATS, chats.toString()).apply()
    }

    @Synchronized
    fun loadChats(): List<JackChatSession> {
        val chats = readChats()
        val result = mutableListOf<JackChatSession>()
        val keys = chats.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = chats.optJSONObject(key) ?: continue
            result.add(parseSession(item))
        }
        return result.sortedByDescending { it.updatedAt }
    }

    @Synchronized
    fun loadChat(id: String): List<JackChatMessage> {
        val item = readChats().optJSONObject(id) ?: return emptyList()
        return parseSession(item).messages
    }

    @Synchronized
    fun deleteChat(id: String) {
        val chats = readChats()
        chats.remove(id)
        prefs.edit().putString(KEY_CHATS, chats.toString()).apply()
    }

    @Synchronized
    fun clearChats() {
        prefs.edit().remove(KEY_CHATS).apply()
    }

    fun isMemoryEnabled(): Boolean = prefs.getBoolean(KEY_MEMORY_ENABLED, true)

    fun setMemoryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MEMORY_ENABLED, enabled).apply()
    }

    @Synchronized
    fun addMemory(text: String): JackSavedMemory {
        val clean = text.trim().take(300)
        require(clean.isNotEmpty()) { "Memory cannot be empty" }
        val memory = JackSavedMemory(UUID.randomUUID().toString(), clean, System.currentTimeMillis())
        val all = readMemories()
        all.put(JSONObject().put("id", memory.id).put("text", memory.text).put("savedAt", memory.savedAt))
        prefs.edit().putString(KEY_MEMORIES, all.toString()).apply()
        return memory
    }

    @Synchronized
    fun loadMemories(): List<JackSavedMemory> {
        val all = readMemories()
        return (0 until all.length()).mapNotNull { index ->
            all.optJSONObject(index)?.let {
                JackSavedMemory(it.optString("id"), it.optString("text"), it.optLong("savedAt"))
            }
        }.sortedByDescending { it.savedAt }
    }

    @Synchronized
    fun deleteMemory(id: String) {
        val updated = JSONArray()
        loadMemories().filterNot { it.id == id }.forEach {
            updated.put(JSONObject().put("id", it.id).put("text", it.text).put("savedAt", it.savedAt))
        }
        prefs.edit().putString(KEY_MEMORIES, updated.toString()).apply()
    }

    @Synchronized
    fun clearMemories() {
        prefs.edit().remove(KEY_MEMORIES).apply()
    }

    private fun readChats(): JSONObject = try {
        JSONObject(prefs.getString(KEY_CHATS, "{}") ?: "{}")
    } catch (_: Exception) {
        JSONObject()
    }

    private fun readMemories(): JSONArray = try {
        JSONArray(prefs.getString(KEY_MEMORIES, "[]") ?: "[]")
    } catch (_: Exception) {
        JSONArray()
    }

    private fun parseSession(item: JSONObject): JackChatSession {
        val array = item.optJSONArray("messages") ?: JSONArray()
        val messages = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let {
                JackChatMessage(it.optString("role"), it.optString("content"))
            }
        }
        return JackChatSession(
            item.optString("id"),
            item.optString("title", "Chat"),
            item.optLong("updatedAt"),
            messages
        )
    }

    companion object {
        private const val KEY_CHATS = "chat_sessions"
        private const val KEY_MEMORIES = "approved_memories"
        private const val KEY_MEMORY_ENABLED = "memory_enabled"
    }
}
