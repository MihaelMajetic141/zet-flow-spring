package hr.zetflowspring.websocket

import hr.zetflowspring.service.GtfsService
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.web.socket.messaging.SessionConnectEvent
import org.springframework.web.socket.messaging.SessionDisconnectEvent

@Component
class WebSocketEventListener(
    private val gtfsService: GtfsService,
    // private val messagingTemplate: SimpMessagingTemplate
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @EventListener
    fun handleSessionConnected(event: SessionConnectEvent) {
        // val accessor = StompHeaderAccessor.wrap(event.message)
        synchronized(gtfsService) {
            gtfsService.activeConnections++
            log.info("STOMP client connected. Active: ${gtfsService.activeConnections}")
            if (gtfsService.activeConnections == 1 && gtfsService.routes != null) { //ToDo: Maybe check for other vals
                gtfsService.performRealtimeFetchAndBroadcast()
            }
        }
    }

    @EventListener
    fun handleSessionDisconnected(event: SessionDisconnectEvent) {
        synchronized(gtfsService) {
            if (gtfsService.activeConnections > 0) {
                gtfsService.activeConnections--
            }
            log.info("STOMP client disconnected. Active: ${gtfsService.activeConnections}")
        }
    }

//    @EventListener
//    fun handleSessionSubscribe(event: SessionSubscribeEvent) {
//        val accessor = StompHeaderAccessor.wrap(event.message)
//        if (accessor.destination == "/topic/gtfs-updates") {  // Check the topic
//            gtfsService.mergedData?.let {
//                messagingTemplate.convertAndSendToUser(
//                    accessor.user?.name ?: return,  // Send to specific user/session
//                    "/topic/gtfs-updates",  // Or use a user-specific queue like /user/queue/gtfs
//                    json.encodeToString(it)
//                )
//            }
//        }
//    }
}
