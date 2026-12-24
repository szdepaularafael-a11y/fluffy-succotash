package com.ascension.ai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OpenAiCompatibleClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun reply(config: ApiConfig, history: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        require(config.apiKey.isNotBlank()) { "Configure sua chave de API nas configurações." }
        require(config.model.isNotBlank()) { "Informe o identificador do modelo." }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", config.systemPrompt))
            history.forEach { put(JSONObject().put("role", it.role).put("content", it.content)) }
        }
        val payload = JSONObject()
            .put("model", config.model)
            .put("messages", messages)
            .put("stream", false)
            .toString()
        val request = Request.Builder()
            .url(EndpointTools.chatCompletionsUrl(config.baseUrl))
            .header("Authorization", "Bearer ${config.apiKey}")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "Erro HTTP ${response.code}. Verifique provedor, modelo e chave.")
            }
            val root = JSONObject(body)
            root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("O provedor respondeu, mas não retornou conteúdo de mensagem compatível.")
        }
    }
}
