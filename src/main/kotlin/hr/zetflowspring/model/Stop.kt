package hr.zetflowspring.model

import kotlinx.serialization.Serializable

@Serializable
data class Stop (
    val stopId: String? = null,
    val stopCode: String? = null,
    val stopName: String? = null,
    val stopDesc: String? = null,
    val stopLat: Double? = null,
    val stopLon: Double? = null,
    val zoneId: String? = null,
    val stopUrl: String? = null,
    val locationType: String? = null,
    val parentStation: Int? = null,
)

//stop_id,stop_code,stop_name,stop_desc,stop_lat,stop_lon,zone_id,stop_url,location_type,parent_station
//"98_1","1","Črnomerec",,45.815002,15.934932,,,0,98