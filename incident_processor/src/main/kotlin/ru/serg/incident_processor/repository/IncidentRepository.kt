package ru.serg.incident_processor.repository

import org.jooq.DSLContext
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.name
import org.jooq.impl.DSL.table
import org.jooq.impl.SQLDataType
import org.springframework.stereotype.Repository
import ru.serg.incident_processor.processing.Incident
import ru.serg.incident_processor.processing.normalization.classification.IncidentType

@Repository
class IncidentRepository(
    private val dslContext: DSLContext,
) {
    private val incidentTypeDataType = SQLDataType.VARCHAR.asEnumDataType(IncidentType::class.java)

    private val incident = table(name("incident"))
    private val idField = field(name("id"), SQLDataType.BIGINT)
    private val textField = field(name("text"), SQLDataType.VARCHAR)
    private val typeField = field(name("type"), incidentTypeDataType)
    private val districtField = field(name("district"), SQLDataType.VARCHAR.nullable(true))
    private val areaField = field(name("area"), SQLDataType.VARCHAR.nullable(true))
    private val publishedAtField = field(name("published_at"), SQLDataType.OFFSETDATETIME)

    fun saveAll(incidents: Collection<Incident>) {
        if (incidents.isEmpty()) {
            return
        }

        val insert = dslContext.insertInto(
            incident,
            textField,
            typeField,
            districtField,
            areaField,
            publishedAtField,
        )

        incidents.fold(insert) { query, item ->
            query.values(
                item.text,
                item.type,
                item.district,
                item.area,
                item.publishedAt.toOffsetDateTime(),
            )
        }.execute()
    }
}
