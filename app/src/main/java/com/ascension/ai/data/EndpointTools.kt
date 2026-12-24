package com.ascension.ai.data

object EndpointTools {
    fun chatCompletionsUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        require(clean.startsWith("https://", ignoreCase = true)) {
            "Use um endereço HTTPS para proteger suas credenciais."
        }
        return when {
            clean.endsWith("/chat/completions", ignoreCase = true) -> clean
            clean.endsWith("/v1", ignoreCase = true) -> "$clean/chat/completions"
            else -> "$clean/v1/chat/completions"
        }
    }
}
