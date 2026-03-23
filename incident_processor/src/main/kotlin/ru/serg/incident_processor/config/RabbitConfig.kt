package ru.serg.incident_processor.config

import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.rabbit.annotation.EnableRabbit
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableRabbit
@EnableConfigurationProperties(RabbitProperties::class)
class RabbitConfig {

    @Bean
    fun rawIncidentsExchange(properties: RabbitProperties): TopicExchange =
        TopicExchange(properties.exchange, true, false)

    @Bean
    fun rawIncidentsQueue(properties: RabbitProperties): Queue =
        QueueBuilder.durable(properties.queue).build()

    @Bean
    fun rawIncidentsBinding(
        rawIncidentsQueue: Queue,
        rawIncidentsExchange: TopicExchange,
        properties: RabbitProperties,
    ): Binding = BindingBuilder.bind(rawIncidentsQueue)
        .to(rawIncidentsExchange)
        .with(properties.routingKey)
}

@ConfigurationProperties("app.rabbit")
data class RabbitProperties(
    val exchange: String,
    val queue: String,
    val routingKey: String,
)
