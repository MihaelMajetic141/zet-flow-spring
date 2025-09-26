package hr.zetflowspring.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception::class)
    fun handleGeneralError(ex: Exception): ResponseEntity<MutableMap<String?, Any?>?> {
        val body: MutableMap<String?, Any?> = HashMap<String?, Any?>()
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value())
        body.put("error", "Internal server error")
        body.put("message", ex.message)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body<MutableMap<String?, Any?>?>(body)
    }

}