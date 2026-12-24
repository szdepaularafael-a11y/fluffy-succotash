package com.ascension.ai.data

import java.util.UUID

data class ChatMessage(
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Nova conversa",
    val messages: List<ChatMessage> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ApiConfig(
    val baseUrl: String = "https://api.openai.com",
    val model: String = "gpt-4o-mini",
    val apiKey: String = "",
    val systemPrompt: String = "Você é o Ascension AI, um assistente útil, preciso e transparente. Não invente resultados nem capacidades."
)
