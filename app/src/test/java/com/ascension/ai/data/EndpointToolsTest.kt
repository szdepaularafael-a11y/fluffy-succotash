package com.ascension.ai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EndpointToolsTest {
    @Test fun appendsVersionAndPath() {
        assertEquals("https://example.com/v1/chat/completions", EndpointTools.chatCompletionsUrl("https://example.com"))
    }
    @Test fun appendsOnlyChatPathWhenV1Provided() {
        assertEquals("https://example.com/v1/chat/completions", EndpointTools.chatCompletionsUrl("https://example.com/v1/"))
    }
    @Test fun doesNotDuplicateExistingPath() {
        assertEquals("https://example.com/v1/chat/completions", EndpointTools.chatCompletionsUrl("https://example.com/v1/chat/completions"))
    }
    @Test fun rejectsInsecureHttp() {
        assertThrows(IllegalArgumentException::class.java) { EndpointTools.chatCompletionsUrl("http://example.com") }
    }
}
