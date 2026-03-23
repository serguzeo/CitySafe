package ru.serg.incident_processor.processing

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import ru.serg.incident_processor.processing.Incident
import ru.serg.incident_processor.processing.normalization.IncidentNormalizer
import ru.serg.incident_processor.repository.FailedIncidentInboxItem
import ru.serg.incident_processor.repository.IncidentInboxRepository
import ru.serg.incident_processor.repository.IncidentRepository
import java.time.OffsetDateTime
import kotlin.collections.plusAssign
import kotlin.random.Random

@Component
class IncidentInboxProcessingJob(
    private val incidentInboxRepository: IncidentInboxRepository,
    private val incidentRepository: IncidentRepository,
    private val incidentNormalizer: IncidentNormalizer,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "*/15 * * * * *")
    @SchedulerLock(name = "incidentInboxProcessingJob", lockAtMostFor = "PT5M", lockAtLeastFor = "PT1S")
    fun processBatch() {
        val now = OffsetDateTime.now()
        val batch = incidentInboxRepository.fetchBatchToProcess(limit = BATCH_SIZE, now = now)

        if (batch.isEmpty()) {
            return
        }

        val completedIds = mutableListOf<Long>()
        val failedItems = mutableListOf<FailedIncidentInboxItem>()
        val processedIncidents = mutableListOf<Incident>()

        batch.forEach { inboxItem ->
            try {
                incidentNormalizer.process(inboxItem.rawIncident)?.let { processedIncidents.add(it) }
                completedIds += inboxItem.id
            } catch (exception: Exception) {
                failedItems += FailedIncidentInboxItem(
                    id = inboxItem.id,
                    attempts = inboxItem.attempts + 1,
                    nextAttemptAt = nextAttemptAt(now),
                    errorMessage = buildErrorMessage(exception),
                )
            }
        }

        incidentRepository.saveAll(processedIncidents)
        incidentInboxRepository.markCompleted(completedIds)
        incidentInboxRepository.markFailed(failedItems)

        logger.info(
            "Processed incident inbox batch: total={}, completed={}, failed={}",
            batch.size,
            completedIds.size,
            failedItems.size,
        )
    }

    private fun nextAttemptAt(now: OffsetDateTime): OffsetDateTime {
        val jitterMinutes = Random.nextLong(until = MAX_JITTER_MINUTES + 1)
        return now.plusMinutes(BASE_RETRY_DELAY_MINUTES + jitterMinutes)
    }

    private fun buildErrorMessage(exception: Exception): String {
        val message = exception.message ?: exception::class.simpleName ?: "Processing failed"
        return message.take(MAX_ERROR_MESSAGE_LENGTH)
    }

    companion object {
        private const val BATCH_SIZE = 5
        private const val BASE_RETRY_DELAY_MINUTES = 5L
        private const val MAX_JITTER_MINUTES = 3L
        private const val MAX_ERROR_MESSAGE_LENGTH = 1_000
    }
}