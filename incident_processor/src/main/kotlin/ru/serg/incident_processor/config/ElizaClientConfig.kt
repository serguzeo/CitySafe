package ru.serg.incident_processor.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient

@Configuration
@EnableConfigurationProperties(ElizaClientProperties::class)
class ElizaClientConfig {

    @Bean
    fun elizaRestClient(properties: ElizaClientProperties): RestClient = RestClient.builder()
        .baseUrl(properties.baseUrl)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "OAuth ${properties.token}")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
        .build()
}

@ConfigurationProperties("app.ai.eliza")
data class ElizaClientProperties(
    val baseUrl: String,
    val chatCompletionsPath: String,
    val token: String,
    val model: String,
)
