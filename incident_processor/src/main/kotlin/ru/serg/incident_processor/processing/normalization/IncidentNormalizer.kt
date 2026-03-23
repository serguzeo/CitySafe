package ru.serg.incident_processor.processing.normalization

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import ru.serg.incident_processor.messaging.RawIncidentMessage
import ru.serg.incident_processor.processing.Incident
import ru.serg.incident_processor.processing.normalization.classification.IncidentClassificationService
import ru.serg.incident_processor.processing.normalization.geocode.GeocodeResult
import ru.serg.incident_processor.processing.normalization.geocode.GeocodeService

@Service
class IncidentNormalizer(
    private val geocodeService: GeocodeService,
    private val classificationService: IncidentClassificationService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun process(incident: RawIncidentMessage): Incident? {
        val place = extractPlace(incident)
        val type = classificationService.classify(incident)
        return Incident(
            text = incident.text,
            type = type,
            district = place?.district,
            area = place?.area,
            publishedAt = incident.publishedAt?.toZonedDateTime()!!,
        )
    }

    private fun extractPlace(incident: RawIncidentMessage): GeocodeResult? {
        val place = geocodeService.extractPlace(incident.text)
        if (place == null) logger.warn("Could not extract place from ${incident.text}, source id ${incident.sourceId}")

        return place?.let {
            val result = geocodeService.geocode(it)
            if (result == null) logger.warn("Could not extract geocode from place $it, source id ${incident.sourceId}")
            result
        }
    }
}
