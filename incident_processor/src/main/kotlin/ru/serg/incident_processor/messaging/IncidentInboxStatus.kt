package ru.serg.incident_processor.messaging

import org.jooq.EnumType
import org.jooq.Schema

enum class IncidentInboxStatus : EnumType {
    NEW,
    PROCESSING,
    COMPLETED,
    FAILED,
    ;

    fun dbValue(): String = name.lowercase()

    override fun getLiteral(): String = dbValue()

    override fun getName(): String = PG_ENUM_NAME

    override fun getSchema(): Schema? = null

    companion object {
        private const val PG_ENUM_NAME = "incident_processing_status"
    }
}
