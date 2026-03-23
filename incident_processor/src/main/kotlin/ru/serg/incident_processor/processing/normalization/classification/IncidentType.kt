package ru.serg.incident_processor.processing.normalization.classification

import org.jooq.EnumType
import org.jooq.Schema

enum class IncidentType(val label: String) : EnumType {
    TRAFFIC_ACCIDENT("ДТП"),
    FIRE("Пожар"),
    CRIME("Преступление"),
    INFRASTRUCTURE_FAILURE("Коммунальная авария"),
    NATURAL_DISASTER("Стихийное бедствие"),
    PUBLIC_SAFETY_THREAT("Угроза общественной безопасности"),
    MEDICAL_EMERGENCY("Медицинское ЧП"),
    OTHER("Другое");

    override fun getLiteral(): String = name.lowercase()

    override fun getName(): String = PG_ENUM_NAME

    override fun getSchema(): Schema? = null

    companion object {
        private const val PG_ENUM_NAME = "incident_type"

        fun fromValue(value: String): IncidentType = entries.find {
            it.name.equals(value.trim(), ignoreCase = true)
        } ?: OTHER
    }
}
