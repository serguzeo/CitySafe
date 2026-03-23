package ru.serg.incident_processor.repository

import org.jooq.DSLContext
import org.jooq.JSONB
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.name
import org.jooq.impl.DSL.table
import org.jooq.impl.SQLDataType
import org.springframework.stereotype.Repository
import com.fasterxml.jackson.databind.ObjectMapper
import ru.serg.incident_processor.messaging.IncidentInboxStatus
import ru.serg.incident_processor.messaging.RawIncidentMessage
import java.time.OffsetDateTime

@Repository
class IncidentInboxRepository(
    private val dslContext: DSLContext,
    private val objectMapper: ObjectMapper,
) {
    private val statusDataType = SQLDataType.VARCHAR.asEnumDataType(IncidentInboxStatus::class.java)
    private val incidentInbox = table(name("incident_inbox"))
    private val idField = field(name("id"), SQLDataType.BIGINT)
    private val sourceField = field(name("source"), SQLDataType.VARCHAR)
    private val sourceIdField = field(name("source_id"), SQLDataType.VARCHAR)
    private val titleField = field(name("title"), SQLDataType.VARCHAR.nullable(true))
    private val textField = field(name("text"), SQLDataType.VARCHAR)
    private val urlField = field(name("url"), SQLDataType.VARCHAR.nullable(true))
    private val publishedAtField = field(name("published_at"), SQLDataType.OFFSETDATETIME.nullable(true))
    private val collectedAtField = field(name("collected_at"), SQLDataType.OFFSETDATETIME)
    private val dataField = field(name("data"), SQLDataType.JSONB)
    private val statusField = field(name("status"), statusDataType)
    private val attemptsField = field(name("attempts"), SQLDataType.SMALLINT)
    private val nextAttemptAtField = field(name("next_attempt_at"), SQLDataType.OFFSETDATETIME.nullable(true))
    private val errorMessageField = field(name("error_message"), SQLDataType.VARCHAR.nullable(true))

    fun save(rawIncident: RawIncidentMessage): Boolean {
        val dataJson = rawIncident.data?.let(objectMapper::writeValueAsString) ?: "{}"

        return dslContext.insertInto(incidentInbox)
            .set(sourceField, rawIncident.source)
            .set(sourceIdField, rawIncident.sourceId)
            .set(titleField, rawIncident.title)
            .set(textField, rawIncident.text)
            .set(urlField, rawIncident.url)
            .set(publishedAtField, rawIncident.publishedAt)
            .set(collectedAtField, rawIncident.collectedAt)
            .set(dataField, JSONB.jsonb(dataJson))
            .onConflict(sourceField, sourceIdField)
            .doNothing()
            .execute() > 0
    }

    fun fetchBatchToProcess(limit: Int, now: OffsetDateTime): List<IncidentInboxItem> = dslContext
        .select(
            idField,
            sourceField,
            sourceIdField,
            titleField,
            textField,
            urlField,
            publishedAtField,
            collectedAtField,
            dataField,
            attemptsField,
        )
        .from(incidentInbox)
        .where(
            statusField.`in`(
                IncidentInboxStatus.NEW,
                IncidentInboxStatus.FAILED,
            ),
        )
        .and(attemptsField.lt(MAX_ATTEMPTS.toShort()))
        .and(nextAttemptAtField.isNull().or(nextAttemptAtField.le(now)))
        .orderBy(nextAttemptAtField.asc().nullsFirst(), idField.asc())
        .limit(limit)
        .fetch { record ->
            IncidentInboxItem(
                id = record[idField]!!,
                attempts = record[attemptsField]!!.toInt(),
                rawIncident = RawIncidentMessage(
                    source = record[sourceField]!!,
                    sourceId = record[sourceIdField]!!,
                    title = record[titleField],
                    text = record[textField]!!,
                    url = record[urlField],
                    publishedAt = record[publishedAtField],
                    collectedAt = record[collectedAtField]!!,
                    data = record[dataField]
                        ?.data()
                        ?.let(objectMapper::readTree),
                ),
            )
        }

    fun markCompleted(ids: Collection<Long>) {
        if (ids.isEmpty()) {
            return
        }

        dslContext.update(incidentInbox)
            .set(statusField, IncidentInboxStatus.COMPLETED)
            .set(errorMessageField, null as String?)
            .where(idField.`in`(ids))
            .execute()
    }

    fun markFailed(failures: Collection<FailedIncidentInboxItem>) {
        if (failures.isEmpty()) {
            return
        }

        dslContext.batch(
            failures.map { failure ->
                dslContext.update(incidentInbox)
                    .set(statusField, IncidentInboxStatus.FAILED)
                    .set(attemptsField, failure.attempts.toShort())
                    .set(nextAttemptAtField, failure.nextAttemptAt)
                    .set(errorMessageField, failure.errorMessage)
                    .where(idField.eq(failure.id))
            },
        ).execute()
    }

    companion object {
        private const val MAX_ATTEMPTS = 3
    }
}

data class IncidentInboxItem(
    val id: Long,
    val attempts: Int,
    val rawIncident: RawIncidentMessage,
)

data class FailedIncidentInboxItem(
    val id: Long,
    val attempts: Int,
    val nextAttemptAt: OffsetDateTime,
    val errorMessage: String,
)
