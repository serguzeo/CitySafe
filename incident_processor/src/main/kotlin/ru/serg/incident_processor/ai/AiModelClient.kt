package ru.serg.incident_processor.ai

interface AiModelClient {
    fun generate(systemPrompt: String, userPrompt: String): String
}
