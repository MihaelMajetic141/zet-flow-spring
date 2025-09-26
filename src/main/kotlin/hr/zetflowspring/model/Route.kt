package hr.zetflowspring.model

import kotlinx.serialization.Serializable

@Serializable
data class Route(
    val routeId: String? = null,
    val routeLongName: String? = null,
    val routeType: String? = null,
)

//route_id,agency_id,route_short_name,route_long_name,route_desc,route_type,route_url,route_color,route_text_color
//2,0,"2","Črnomerec - Savišće",,0,,"ffffff","000000"