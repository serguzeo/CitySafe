package ru.serg.incident_processor.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient

@Configuration
@EnableConfigurationProperties(YandexSuggestProperties::class)
class YandexSuggestConfig {

    @Bean
    fun yandexSuggestRestClient(properties: YandexSuggestProperties): RestClient = RestClient.builder()
        .baseUrl(properties.baseUrl)
        .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
        .build()
}

@ConfigurationProperties("app.geocode.yandex-suggest")
data class YandexSuggestProperties(
    val baseUrl: String,
    val path: String,
    val apiKey: String,
)
