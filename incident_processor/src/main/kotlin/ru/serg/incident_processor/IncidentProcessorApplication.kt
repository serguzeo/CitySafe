package ru.serg.incident_processor

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class IncidentProcessorApplication

fun main(args: Array<String>) {
    runApplication<IncidentProcessorApplication>(*args)
}
