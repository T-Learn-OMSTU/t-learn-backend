package ru.tlearn.api.handler

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.OtpDeliveryException
import ru.tlearn.service.model.OtpExpiredException
import ru.tlearn.service.model.OtpInvalidException
import ru.tlearn.service.model.OtpSendRateLimitExceededException
import ru.tlearn.service.model.OtpVerifyRateLimitExceededException

@RestControllerAdvice
class AuthExceptionHandler {
    @ExceptionHandler(OtpSendRateLimitExceededException::class)
    fun handleSendRateLimit(exception: OtpSendRateLimitExceededException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.TOO_MANY_REQUESTS)
            .body(
                Error(
                    code = "SEND_OTP_RATE_LIMIT_EXCEEDED",
                    message =
                        exception.message
                            ?: "Too many requests",
                ),
            )

    @ExceptionHandler(OtpVerifyRateLimitExceededException::class)
    fun handleVerifyRateLimit(exception: OtpVerifyRateLimitExceededException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.TOO_MANY_REQUESTS)
            .body(
                Error(
                    code = "VERIFY_RATE_LIMIT_EXCEEDED",
                    message =
                        exception.message
                            ?: "Too many attempts",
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

    @ExceptionHandler(OtpExpiredException::class)
    fun handleExpired(exception: OtpExpiredException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(
                Error(
                    code = "VERIFY_INVALID_OTP",
                    message = "Неверный или просроченный код подтверждения",
                ),
            )

    @ExceptionHandler(OtpInvalidException::class)
    fun handleInvalid(exception: OtpInvalidException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(
                Error(
                    code = "VERIFY_INVALID_OTP",
                    message = "Неверный или просроченный код подтверждения",
                ),
            )
}
