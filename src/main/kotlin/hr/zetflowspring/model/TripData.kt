package hr.zetflowspring.model

import kotlinx.serialization.Serializable


@Serializable
data class TripData(
    val routeId: String? = null,
    val serviceId: String? = null,
    val tripId: String? = null,
    val tripHeadsign: String? = null,
    val tripShortName: String? = null,
    val directionId: Int? = null,
    val blockId: Int? = null,
    val shapeId: String? = null,
)

//route_id,service_id,trip_id,trip_headsign,trip_short_name,direction_id,block_id,shape_id
//268,"0_10","0_10_26820_268_20003","V. Gorica",,0,26820,"268_18"
