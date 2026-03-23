package ru.serg.incident_processor.messaging

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.annotation.JsonNaming
import java.time.OffsetDateTime

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy::class)
data class RawIncidentMessage(
    val source: String,
    val sourceId: String,
    val title: String?,
    val text: String,
    val url: String?,
    val publishedAt: OffsetDateTime?,
    val collectedAt: OffsetDateTime,
    val data: JsonNode? = null,
)
