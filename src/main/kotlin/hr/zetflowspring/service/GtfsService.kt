package hr.zetflowspring.service

import com.google.protobuf.LazyStringArrayList.emptyList
import com.google.transit.realtime.GtfsRealtime
import com.opencsv.CSVParserBuilder
import com.opencsv.CSVReaderBuilder
import hr.zetflowspring.model.Route
import hr.zetflowspring.model.Stop
import hr.zetflowspring.model.StopTimes
import hr.zetflowspring.model.TripData
import hr.zetflowspring.model.dto.StopTimeDTO
import hr.zetflowspring.model.dto.TripDTO
import hr.zetflowspring.model.dto.VehicleDTO
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.CrossOrigin
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt


@Service
@CrossOrigin(origins = ["http://localhost:4200"])
class GtfsService(
    private val messagingTemplate: SimpMessagingTemplate
) {

    private val httpClient: HttpClient = HttpClient.newHttpClient()
    private val json = Json { prettyPrint = false }

    private val realtimeUrl = "https://www.zet.hr/gtfs-rt-protobuf"

    // Note: sometimes latest data is day ahead which can cause issues when fetching live trip related data
    private val staticUrl = "https://www.zet.hr/gtfs-scheduled/latest" // "https://www.zet.hr/gtfs-scheduled/scheduled-000-000377.zip" https://www.zet.hr/preuzimanja/odredbe/datoteke-u-gtfs-formatu/669

    @Volatile
    var routes: List<Route>? = null

    @Volatile
    var stops: List<Stop>? = null

    @Volatile
    var stopTimes: List<StopTimes>? = null

    @Volatile
    var tripDataList: List<TripData>? = null

    @Volatile
    var mergedData: List<VehicleDTO>? = null

    @Volatile
    var activeConnections: Int = 0

    // @PostConstruct
    fun init() {
        println("Server starting: Fetching initial data...")
        val initialDataMap: Map<String, List<*>>? = fetchInitialData()

        // ToDo: save to database

        routes = (initialDataMap?.get("routes") ?: emptyList()) as List<Route>?
        stops = (initialDataMap?.get("stops") ?: emptyList()) as List<Stop>?
        stopTimes = (initialDataMap?.get("stopTimes") ?: emptyList()) as List<StopTimes>?
        tripDataList = (initialDataMap?.get("tripData") ?: emptyList()) as List<TripData>?

        if (routes != null && stops != null && stopTimes != null && tripDataList != null) {
            println("Initial data fetched successfully.")
            println("Fetching initial real-time GTFS data...")
            val realtimeData = fetchRealtimeGtfs()
            if (realtimeData != null && realtimeData.entityList.isNotEmpty()) {
                mergedData = mergeInitialData(
                    entities = realtimeData.entityList as List<GtfsRealtime.FeedEntity>,
                    routes = routes!!,
                    stops = stops!!,
                    stopTimes = stopTimes!!,
                    tripDataList = tripDataList!!
                )
                println("Initial data merged successfully.")
            } else {
                println("No initial real-time data. Will populate later.")
            }
        } else {
            println("Failed to fetch initial routes.")
        }
    }

    // @Scheduled(fixedRate = 24 * 60 * 60 * 1000) // 24 hours
    fun refreshStaticData() {
        if (activeConnections == 0) return

        println("Attempting daily data refresh...")
        println("Refreshing initial data...")
        // ToDo: update database
        val initialDataMap: Map<String, List<*>>? = fetchInitialData()

        if (initialDataMap != null) {
            routes = (initialDataMap["routes"] ?: emptyList()) as List<Route>?
            stops = (initialDataMap["stops"] ?: emptyList()) as List<Stop>?
            stopTimes = (initialDataMap["stopTimes"] ?: emptyList()) as List<StopTimes>?
            tripDataList = (initialDataMap["tripData"] ?: emptyList()) as List<TripData>?
            println("Data refreshed successfully.")
            if (activeConnections > 0) {
                performRealtimeFetchAndBroadcast()
            }
        } else {
            println("Failed to refresh routes.")
        }
    }

//    @Scheduled(fixedRate = 15 * 1000)
//    fun refreshRealtimeData() {
//        performRealtimeFetchAndBroadcast()
//    }

    fun performRealtimeFetchAndBroadcast(): String? {
        if (activeConnections == 0 || routes == null || stops == null || stopTimes == null || tripDataList == null)
            return null
        println("Fetching real-time GTFS data...")
        val realtimeData = fetchRealtimeGtfs()
        if (realtimeData == null || realtimeData.entityList.isEmpty()) {
            println("No new real-time data.")
            return null
        }
        mergedData = mergeInitialData(
            entities = realtimeData.entityList,
            routes = routes!!,
            stops = stops!!,
            stopTimes = stopTimes!!,
            tripDataList = tripDataList!!
        )
        val payload =  json.encodeToString(mergedData)
        messagingTemplate.convertAndSend("/topic/gtfs-updates", payload)
        return payload
    }
    
    private fun fetchRealtimeGtfs(): GtfsRealtime.FeedMessage? {
        try {
            val request = HttpRequest.newBuilder()
                .uri(URI.create(realtimeUrl))
                .header("Accept", "application/x-protobuf")
                .build()
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
            if (response.statusCode() != 200) throw Exception("Realtime fetch failed: ${response.statusCode()}")
            return GtfsRealtime.FeedMessage.parseFrom(response.body())
        } catch (e: Exception) {
            println("Error fetching realtime data: ${e.message}")
            return null
        }
    }

    fun fetchInitialData(): Map<String, List<*>>? {
        try {
            val response = downloadStaticGtfsData()
            val initialDataMap = mutableMapOf<String, List<*>>()
            ZipInputStream(response.body()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when(entry.name) {
                        "routes.txt" -> {
                            // ToDo: Extract method readRoutes
                            val routes = mutableListOf<Route>()
                            val reader = CSVReaderBuilder(InputStreamReader(zip))
                                .withCSVParser(CSVParserBuilder().withSeparator(',').build())
                                .build()
                            reader.readNext() // Skip header
                            var row: Array<String>? = reader.readNext()
                            while (row != null) {
                                routes.add(
                                    Route(
                                        routeId = row[0].trim(),
                                        routeLongName = row[3].trim(),
                                        routeType = row[5].trim()
                                    )
                                )
                                row = reader.readNext()
                            }
                            println("Extracted ${routes.size} routes.")
                            initialDataMap.put("routes", routes)
                        }
                        "stops.txt" -> {
                            val stops = mutableListOf<Stop>()
                            val reader = CSVReaderBuilder(InputStreamReader(zip))
                                .withCSVParser(CSVParserBuilder().withSeparator(',').build())
                                .build()
                            reader.readNext() // Skip header
                            var row: Array<String>? = reader.readNext()
                            while (row != null) {
                                stops.add(
                                    Stop(
                                        stopId = row[0].trim(),
                                        stopCode = row[1].trim(),
                                        stopName = row[2].trim(),
                                        stopDesc = row[3].trim(),
                                        stopLat = row[4].trim().toDouble(),
                                        stopLon = row[5].trim().toDouble(),
                                        zoneId = row[6].trim(),
                                        stopUrl = row[7].trim(),
                                        locationType = row[8].trim(),
                                        // parentStation = row[9].trim().toInt()
                                    )
                                )
                                row = reader.readNext()
                            }
                            println("Extracted ${stops.size} stops.")
                            initialDataMap.put("stops", stops)
                        }
                        "stop_times.txt" -> {
                            val timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME
                                .withResolverStyle(ResolverStyle.LENIENT)
                            val stopTimes = mutableListOf<StopTimes>()
                            val reader = CSVReaderBuilder(InputStreamReader(zip))
                                .withCSVParser(CSVParserBuilder().withSeparator(',').build())
                                .build()
                            reader.readNext() // Skip header
                            var row: Array<String>? = reader.readNext()
                            while (row != null) {
                                stopTimes.add(
                                    StopTimes(
                                        tripId = row[0].trim(),
                                        arrivalTime = LocalTime.parse(row[1].trim(), timeFormatter),
                                        departureTime = LocalTime.parse(row[2].trim(), timeFormatter),
                                        stopId = row[3].trim(),
                                        stopSequence = row[4].trim(),
                                        stopHeadsign = row[5].trim(),
                                        pickupType = row[6].trim(),
                                        dropOffType = row[7].trim(),
                                        shapeDistTraveled = row[8].trim()
                                    )
                                )
                                row = reader.readNext()
                            }
                            println("Extracted ${stopTimes.size} stop times.")
                            initialDataMap.put("stopTimes", stopTimes)
                        }
                        "trips.txt" -> {
                            val tripData = mutableListOf<TripData>()
                            val reader = CSVReaderBuilder(InputStreamReader(zip))
                                .withCSVParser(CSVParserBuilder().withSeparator(',').build())
                                .build()
                            reader.readNext() // Skip header
                            var row: Array<String>? = reader.readNext()
                            while (row != null) {
                                tripData.add(
                                    TripData(
                                        routeId = row[0].trim(),
                                        serviceId = row[1].trim(),
                                        tripId = row[2].trim(),
                                        tripHeadsign = row[3].trim(),
                                        tripShortName = row[4].trim(),
                                        directionId = row[5].trim().toInt(),
                                        blockId = row[6].trim().toInt(),
                                        shapeId = row[7].trim()
                                    )
                                )
                                row = reader.readNext()
                            }
                            println("Extracted ${tripData.size} trip data.")
                            initialDataMap.put("tripData", tripData)
                        }
                    }
                    entry = zip.nextEntry
                }
            }
            return initialDataMap
        } catch (e: Exception) {
            println("Error fetching static GTFS: ${e.message}")
            return null
        }
    }

    private fun mergeInitialData(
        entities: List<GtfsRealtime.FeedEntity>,
        routes: List<Route>,
        stops: List<Stop>,
        stopTimes: List<StopTimes>,
        tripDataList: List<TripData>
    ): List<VehicleDTO> {

        val merged = mutableMapOf<String, MutableMap<String, Any?>>()
        val routeMap = routes.associateBy { it.routeId }
        val stopMap = stops.associateBy { it.stopId }
        val stopTimesMap = stopTimes.associateBy { it.tripId }
        val tripDataMap = tripDataList.groupBy { it.tripId }

        entities.forEach { entity ->
            val baseId = entity.id.split("_")[0]
            val current = merged.getOrPut(baseId) { mutableMapOf("id" to baseId) }

            if (entity.hasTripUpdate()) {
                current["tripUpdate"] = entity.tripUpdate
            }
            if (entity.hasVehicle()) {
                val vehicle = current.getOrPut("vehicle") {
                    mutableMapOf<String, Any?>() } as MutableMap<String, Any?>

                if (entity.vehicle.hasPosition())
                    vehicle["position"] = entity.vehicle.position
                if (entity.vehicle.hasTrip())
                    vehicle["trip"] = entity.vehicle.trip
                if (entity.vehicle.hasVehicle())
                    vehicle["vehicle"] = entity.vehicle.vehicle
                if (entity.vehicle.hasTimestamp())
                    vehicle["timestamp"] = entity.vehicle.timestamp
                if (entity.vehicle.hasCurrentStopSequence())
                    vehicle["currentStopSequence"] = entity.vehicle.currentStopSequence
                if (entity.vehicle.hasCurrentStatus())
                    vehicle["currentStatus"] = entity.vehicle.currentStatus
                if (entity.vehicle.hasStopId())
                    vehicle["stopId"] = entity.vehicle.stopId
                if (entity.vehicle.hasCongestionLevel())
                    vehicle["congestionLevel"] = entity.vehicle.congestionLevel
                if (entity.vehicle.hasOccupancyStatus())
                    vehicle["occupancyStatus"] = entity.vehicle.occupancyStatus
                if (entity.vehicle.hasOccupancyPercentage())
                    vehicle["occupancyPercentage"] = entity.vehicle.occupancyPercentage
                if (entity.vehicle.multiCarriageDetailsCount > 0) {
                    vehicle["multiCarriageDetails"] = entity.vehicle.multiCarriageDetailsList
                }
            }

            val tripUpdate = current["tripUpdate"] as? GtfsRealtime.TripUpdate
            val vehicle = current["vehicle"] as? MutableMap<String, Any?>

            val routeId = tripUpdate?.trip?.routeId
                ?: (vehicle?.get("trip") as? GtfsRealtime.TripDescriptor)?.routeId
            if (routeId != null) {
                val routeInfo = routeMap[routeId]
                if (routeInfo != null) {
                    vehicle?.put("routeType", routeInfo.routeType)
                    vehicle?.put("routeLongName", routeInfo.routeLongName)
                }
            }
        }

        return merged.values.mapNotNull { data ->
            val vehicle = data["vehicle"] as? Map<String, Any?>
            val position = vehicle?.get("position") as? GtfsRealtime.Position
            val lat = position?.latitude?.toDouble()
            val lon = position?.longitude?.toDouble()
            if (lat == null || lon == null) return@mapNotNull null
            val tripId = (data["tripUpdate"] as? GtfsRealtime.TripUpdate)?.trip?.tripId

            VehicleDTO(
                id = data["id"] as? String,
                routeId = (data["tripUpdate"] as? GtfsRealtime.TripUpdate)?.trip?.routeId,
                routeType = vehicle["routeType"] as? String,
                routeLongName = vehicle["routeLongName"] as? String,
                latitude = (lat * 1_000_000.0).roundToInt() / 1_000_000.0,
                longitude = (lon * 1_000_000.0).roundToInt() / 1_000_000.0,
                tripId = tripId
            )
        }
    }


    fun getTripData(tripId: String): TripDTO {
        val tripData = tripDataList?.firstOrNull { it.tripId.equals(tripId) }
            ?: throw IllegalArgumentException("No trip found for tripId: $tripId")

        val routeId = tripData.routeId
        val route = routes?.firstOrNull { it.routeId == routeId }
            ?: throw IllegalArgumentException("No route found for routeId: $routeId")
        val routeName = route.routeLongName

        val stopsById = this.stops?.associateBy { it.stopId }
        val tripStopTimes = stopTimes?.filter { it.tripId == tripId }
            ?.sortedBy { it.arrivalTime }

        val stopTimesData: List<StopTimeDTO>? = tripStopTimes?.mapNotNull { stopTime ->
            val stop = stopsById?.get(stopTime.stopId) ?: return@mapNotNull null
            StopTimeDTO(
                stop.stopName,
                stopTime.arrivalTime,
                stopTime.departureTime,
                stop.stopLat,
                stop.stopLon
            )
        }

        return TripDTO(
            tripId = tripId,
            routeId = routeId,
            routeName = routeName,
            stopTimes = stopTimesData
        )
    }
    

    fun downloadStaticGtfsData(): HttpResponse<InputStream> {
        try {
            println("Downloading static GTFS ZIP...")
            val request = HttpRequest.newBuilder().uri(URI.create(staticUrl)).build()
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream())
            if (response.statusCode() != 200)
                throw Exception("Static fetch failed: ${response.statusCode()}")
            return response
        } catch (e: Exception) {
            println("Error fetching static GTFS: ${e.message}")
            throw e
        }
    }
}