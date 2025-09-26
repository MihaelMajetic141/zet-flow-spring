package hr.zetflowspring.model

import hr.zetflowspring.config.LocalTimeSerializer
import kotlinx.serialization.Serializable
import java.time.LocalTime

@Serializable
data class StopTimes(
    val tripId: String? = null,
    @Serializable(with = LocalTimeSerializer::class)
    val arrivalTime: LocalTime? = null,
    @Serializable(with = LocalTimeSerializer::class)
    val departureTime: LocalTime? = null,
    val stopId: String? = null,
    val stopSequence: String? = null,
    val stopHeadsign: String? = null,
    val pickupType: String? = null,
    val dropOffType: String? = null,
    val shapeDistTraveled: String? = null
)


// trip_id,arrival_time,departure_time,stop_id,stop_sequence,stop_headsign,pickup_type,drop_off_type,shape_dist_traveled
//"0_10_10903_109_20149","14:14:00","14:14:00","99_26",1,"Dugave",,,
//"0_10_10903_109_20149","14:15:00","14:15:00","667_21",2,"Dugave",,,