package ru.serg.incident_processor.processing

import ru.serg.incident_processor.processing.normalization.classification.IncidentType
import java.time.ZonedDateTime

data class Incident(
    val text: String,
    val type: IncidentType,
    val district: String?,
    val area: String?,
    val publishedAt: ZonedDateTime,
)
