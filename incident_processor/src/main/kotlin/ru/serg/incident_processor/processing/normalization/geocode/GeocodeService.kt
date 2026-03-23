package ru.serg.incident_processor.processing.normalization.geocode

import org.springframework.stereotype.Service
import ru.serg.incident_processor.ai.AiModelClient
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import ru.serg.incident_processor.processing.normalization.geocode.suggest.YandexSuggestClient
import ru.serg.incident_processor.processing.normalization.geocode.suggest.YandexSuggestResponse

@Service
class GeocodeService(
    private val aiModelClient: AiModelClient,
    private val yandexSuggestClient: YandexSuggestClient,
    private val objectMapper: ObjectMapper,
) {
    fun extractPlace(text: String): String? =
        aiModelClient.generate(EXTRACT_PLACE_PROMPT, text).takeUnless { it == "null" || it.isBlank() }

    fun geocode(place: String): GeocodeResult? {
        val suggestResponse = suggest(place)?.results?.firstOrNull()

        val geocodeRequest = GeocodeRequest(
            place = suggestResponse?.title?.text ?: place,
            address = suggestResponse?.address
        )
        val response = aiModelClient.generate(GEOCODE_PROMPT, geocodeRequest.toString())

        return runCatching { objectMapper.readValue<GeocodeResult>(response) }.getOrNull()
            ?.takeUnless { it.isEmpty() }
    }

    fun suggest(place: String): YandexSuggestResponse? = try {
        yandexSuggestClient.suggest(place)
    } catch (ex: Exception) {
        ex.printStackTrace()
        null
    }
}
