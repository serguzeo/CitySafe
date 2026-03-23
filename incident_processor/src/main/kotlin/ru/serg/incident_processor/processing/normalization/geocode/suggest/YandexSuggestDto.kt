package ru.serg.incident_processor.processing.normalization.geocode.suggest

import com.fasterxml.jackson.annotation.JsonProperty

data class YandexSuggestResponse(
    val results: List<YandexSuggestResult>?,
)

data class YandexSuggestResult(
    val title: YandexSuggestTextValue?,
    val subtitle: YandexSuggestTextValue?,
    val tags: List<String>?,
    val address: YandexSuggestAddress?,
    val uri: String?,
)

data class YandexSuggestTextValue(
    val text: String?,
)

data class YandexSuggestAddress(
    @param:JsonProperty("formatted_address")
    val formattedAddress: String?,
    val component: List<YandexSuggestAddressComponent>?,
)

data class YandexSuggestAddressComponent(
    val name: String?,
    val kind: List<String>?,
)
