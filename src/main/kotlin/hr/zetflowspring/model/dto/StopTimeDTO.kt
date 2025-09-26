package hr.zetflowspring.model.dto

import java.time.LocalTime

data class StopTimeDTO(
    val stopName: String?,
    val arrivalTime: LocalTime?,
    val departureTime: LocalTime?,
    val latitude: Double?,
    val longitude: Double?
)