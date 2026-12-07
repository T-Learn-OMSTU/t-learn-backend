package ru.tlearn.api.handler

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.OtpDeliveryException
import ru.tlearn.service.model.OtpRateLimitExceededException

@RestControllerAdvice
class AuthExceptionHandler {
    @ExceptionHandler(OtpRateLimitExceededException::class)
    fun handleRateLimit(exception: OtpRateLimitExceededException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.TOO_MANY_REQUESTS)
            .body(
                Error(
                    code = "OTP_RATE_LIMIT_EXCEEDED",
                    message =
                        exception.message
                            ?: "Too many requests",
                ),
            )

    @ExceptionHandler(OtpDeliveryException::class)
    fun handleDelivery(exception: OtpDeliveryException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(
                Error(
                    code = "OTP_INTERNAL_SERVER_ERROR",
                    message = "Failed to send OTP",
                ),
            )
}
