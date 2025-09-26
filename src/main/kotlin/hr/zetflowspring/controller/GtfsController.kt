package hr.zetflowspring.controller

import hr.zetflowspring.service.GtfsService
import jakarta.annotation.PostConstruct
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Controller


@Controller
class GtfsController(
    private val gtfsService: GtfsService,
) {

    @PostConstruct
    fun init() {
        gtfsService.init()
    }

    @Scheduled(fixedRate = 24 * 60 * 60 * 1000)
    fun refreshStaticData() {
        gtfsService.refreshStaticData()
    }

    @MessageMapping("/refreshRealtimeData")
    @Scheduled(fixedRate = 15 * 1000)
    fun refreshRealtimeData() {
        gtfsService.performRealtimeFetchAndBroadcast()
    }

}