package hr.zetflowspring

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class ZetFlowSpringApplication

fun main(args: Array<String>) {
    runApplication<ZetFlowSpringApplication>(*args)
}
