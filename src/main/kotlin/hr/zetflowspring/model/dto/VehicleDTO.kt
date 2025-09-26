package hr.zetflowspring.model.dto

import kotlinx.serialization.Serializable

@Serializable
    data class VehicleDTO(
    val id: String?,
    val routeId: String?,
    val routeType: String?,
    val routeLongName: String?,
    val latitude: Double?,
    val longitude: Double?,
    val tripId: String?
)