package ru.serg.incident_processor.controller

import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import ru.serg.incident_processor.processing.normalization.geocode.GeocodeResult
import ru.serg.incident_processor.processing.normalization.geocode.GeocodeService

@RestController
@RequestMapping("/debug")
class DebugController(
    private val geocodeService: GeocodeService,
) {
    @RequestMapping("/test_eliza")
    fun health(): GeocodeResult? {
        return geocodeService.geocode("Волоколамское шоссе")
    }
}