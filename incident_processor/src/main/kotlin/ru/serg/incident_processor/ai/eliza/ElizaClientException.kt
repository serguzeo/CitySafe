package ru.serg.incident_processor.ai.eliza

class ElizaClientException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
