package ru.serg.incident_processor.processing.normalization.classification

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import ru.serg.incident_processor.ai.AiModelClient
import ru.serg.incident_processor.messaging.RawIncidentMessage

@Service
class IncidentClassificationService(
    private val aiModelClient: AiModelClient,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun classify(incident: RawIncidentMessage): IncidentType {
        val text = incident.text
        val response = runCatching {
            aiModelClient.generate(CLASSIFY_INCIDENT_PROMPT, text)
        }.getOrElse { ex ->
            logger.error("AI classification call failed for text: ${text.take(80)}...", ex)
            return IncidentType.OTHER
        }

        var type = IncidentType.fromValue(response)

        if (type == IncidentType.OTHER && !response.trim().equals("OTHER", ignoreCase = true)) {
            logger.warn("Unrecognized AI classification response '{}', falling back to OTHER", response.trim())
        }
        if (type == IncidentType.OTHER) {
            type = defaultSourceIncidentType(incident)
        }
        logger.debug("Classified incident as {} for text: {}...", type, text.take(80))
        return type
    }

    private fun defaultSourceIncidentType(incident: RawIncidentMessage): IncidentType {
        return when {
            incident.sourceId.startsWith("dtp777") -> IncidentType.TRAFFIC_ACCIDENT
            else -> IncidentType.OTHER
        }
    }
}
