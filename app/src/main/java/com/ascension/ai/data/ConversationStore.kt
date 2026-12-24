package com.ascension.ai.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ConversationStore(context: Context) {
    private val prefs = context.getSharedPreferences("ascension_conversations", Context.MODE_PRIVATE)

    fun load(): List<ChatSession> = runCatching {
        val array = JSONArray(prefs.getString("sessions", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val messagesJson = item.optJSONArray("messages") ?: JSONArray()
                val messages = buildList {
                    for (j in 0 until messagesJson.length()) {
                        val message = messagesJson.getJSONObject(j)
                        add(ChatMessage(message.optString("role"), message.optString("content"), message.optLong("createdAt")))
                    }
                }
                add(ChatSession(item.optString("id"), item.optString("title"), messages, item.optLong("updatedAt")))
            }
        }
    }.getOrDefault(emptyList())

    fun save(sessions: List<ChatSession>) {
        val array = JSONArray()
        sessions.forEach { session ->
            val messages = JSONArray()
            session.messages.forEach { messages.put(JSONObject().put("role", it.role).put("content", it.content).put("createdAt", it.createdAt)) }
            array.put(JSONObject().put("id", session.id).put("title", session.title).put("updatedAt", session.updatedAt).put("messages", messages))
        }
        prefs.edit().putString("sessions", array.toString()).apply()
    }
}
