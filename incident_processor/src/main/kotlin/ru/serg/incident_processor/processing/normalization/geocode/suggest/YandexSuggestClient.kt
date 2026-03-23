package ru.serg.incident_processor.processing.normalization.geocode.suggest

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import ru.serg.incident_processor.config.YandexSuggestProperties

@Component
class YandexSuggestClient(
    private val yandexSuggestRestClient: RestClient,
    private val properties: YandexSuggestProperties,
) {
    fun suggest(text: String, count: Int = 1): YandexSuggestResponse {
        val apiKey = properties.apiKey
        if (apiKey.isBlank()) {
            throw YandexSuggestClientException("Yandex suggest api key is not configured")
        }

        return try {
            yandexSuggestRestClient.get()
                .uri { uriBuilder ->
                    uriBuilder.path(properties.path)
                        .queryParam("apikey", apiKey)
                        .queryParam("text", text)
                        .queryParam("results", count)
                        .queryParam("print_address", 1)
                        .build()
                }
                .retrieve()
                .body(YandexSuggestResponse::class.java)
                ?: throw YandexSuggestClientException("Yandex suggest returned an empty response body")
        } catch (ex: RestClientResponseException) {
            val responseBody = ex.responseBodyAsString.takeIf { it.isNotBlank() } ?: "empty body"
            throw YandexSuggestClientException(
                "Yandex suggest request failed with status ${ex.statusCode}: $responseBody",
                ex,
            )
        } catch (ex: RestClientException) {
            throw YandexSuggestClientException("Yandex suggest request failed: ${ex.message}", ex)
        }
    }
}

class YandexSuggestClientException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
