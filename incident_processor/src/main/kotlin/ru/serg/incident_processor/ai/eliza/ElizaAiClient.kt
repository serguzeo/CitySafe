package ru.serg.incident_processor.ai.eliza

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import ru.serg.incident_processor.ai.AiModelClient
import ru.serg.incident_processor.config.ElizaClientProperties

@Component
class ElizaAiClient(
    private val elizaRestClient: RestClient,
    private val properties: ElizaClientProperties,
) : AiModelClient {

    override fun generate(systemPrompt: String, userPrompt: String): String {
        if (properties.token.isBlank()) {
            throw ElizaClientException("Eliza token is not configured")
        }

        val request = ElizaChatRequest(
            model = properties.model,
            messages = listOf(
                ElizaChatMessage(
                    role = ChatMessageRole.SYSTEM,
                    content = systemPrompt,
                ),
                ElizaChatMessage(
                    role = ChatMessageRole.USER,
                    content = userPrompt,
                ),
            ),
        )

        val response = try {
            elizaRestClient.post()
                .uri(properties.chatCompletionsPath)
                .body(request)
                .retrieve()
                .body(ElizaChatResponse::class.java)
                ?: throw ElizaClientException("Eliza returned an empty response body")
        } catch (ex: RestClientResponseException) {
            val responseBody = ex.responseBodyAsString.takeIf { it.isNotBlank() } ?: "empty body"
            throw ElizaClientException(
                "Eliza request failed with status ${ex.statusCode}: $responseBody",
                ex,
            )
        } catch (ex: RestClientException) {
            throw ElizaClientException("Eliza request failed: ${ex.message}", ex)
        }

        return response.choices
            ?.firstOrNull()
            ?.message
            ?.content
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw ElizaClientException("Eliza returned no message content")
    }
}
