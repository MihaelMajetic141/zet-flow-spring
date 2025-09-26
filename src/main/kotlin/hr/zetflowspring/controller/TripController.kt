package hr.zetflowspring.controller

import hr.zetflowspring.service.GtfsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController


@RestController
@RequestMapping("/api/trip")
class TripController(
    private val gtfsService: GtfsService
) {

    @GetMapping("/getTripInfo/{tripId}")
    fun getRouteInfo(
        @PathVariable("tripId") tripId: String,
    ): ResponseEntity<Any> {
        return ResponseEntity.ok(
            gtfsService.getTripData(tripId)
        )
    }

}