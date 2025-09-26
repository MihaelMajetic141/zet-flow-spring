package hr.zetflowspring.model.dto


data class TripDTO (
    var tripId: String,
    var routeId: String?,
    var routeName: String?,
    var stopTimes: List<StopTimeDTO>?
)