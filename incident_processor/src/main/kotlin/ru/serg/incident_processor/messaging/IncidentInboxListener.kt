package ru.serg.incident_processor.messaging

import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component
import com.fasterxml.jackson.databind.ObjectMapper
import ru.serg.incident_processor.repository.IncidentInboxRepository
import java.nio.charset.StandardCharsets

@Component
class IncidentInboxListener(
    private val objectMapper: ObjectMapper,
    private val incidentInboxRepository: IncidentInboxRepository,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @RabbitListener(queues = ["\${app.rabbit.queue}"])
    fun handle(rawMessageBytes: ByteArray) {
        val rawMessage = rawMessageBytes.toString(StandardCharsets.UTF_8)
        logger.info("Received raw incident message: {}", rawMessage)

        val rawIncident = objectMapper.readValue(rawMessage, RawIncidentMessage::class.java)
        val saved = incidentInboxRepository.save(rawIncident)

        if (saved) {
            logger.info(
                "Stored incident in inbox: source={}, sourceId={}",
                rawIncident.source,
                rawIncident.sourceId,
            )
        }
    }
}
