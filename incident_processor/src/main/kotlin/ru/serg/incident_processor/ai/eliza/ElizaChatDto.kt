package ru.serg.incident_processor.ai.eliza

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonValue

data class ElizaChatRequest(
    val model: String,
    val messages: List<ElizaChatMessage>,
)

data class ElizaChatMessage(
    val role: ChatMessageRole,
    val content: String,
)

enum class ChatMessageRole(
    @get:JsonValue val jsonValue: String,
) {
    SYSTEM("system"),
    USER("user"),
}

data class ElizaChatResponse(
    val choices: List<ElizaChatChoice>?,
    val usage: ElizaChatUsage?,
)

data class ElizaChatChoice(
    val message: ElizaChatMessageContent?,
)

data class ElizaChatMessageContent(
    val content: String?,
)

data class ElizaChatUsage(
    @param:JsonProperty(value = "prompt_tokens")
    val promptTokens: Int?,
    @param:JsonProperty(value = "completion_tokens")
    val completionTokens: Int?,
    @param:JsonProperty(value = "total_tokens")
    val totalTokens: Int?,
)
