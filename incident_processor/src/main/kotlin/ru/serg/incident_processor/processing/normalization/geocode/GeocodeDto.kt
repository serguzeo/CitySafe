package ru.serg.incident_processor.processing.normalization.geocode

import ru.serg.incident_processor.processing.normalization.geocode.suggest.YandexSuggestAddress

data class GeocodeRequest(
    val place: String,
    val address: YandexSuggestAddress?
)

data class GeocodeResult(
    val district: String,
    val area: String,
)

fun GeocodeResult.isEmpty(): Boolean {
    return district.isEmpty() && area.isEmpty()
}
