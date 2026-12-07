package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.OtpDeliveryException
import ru.tlearn.service.model.OtpRateLimitExceededException
import kotlin.test.assertEquals

class AuthExceptionHandlerTest {
    private val handler = AuthExceptionHandler()

    @Test
    fun `maps rate limit exception to too many requests`() {
        val response = handler.handleRateLimit(OtpRateLimitExceededException("Too many requests"))

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.statusCode)
        assertEquals(
            Error(code = "OTP_RATE_LIMIT_EXCEEDED", message = "Too many requests"),
            response.body,
        )
    }

    @Test
    fun `maps delivery exception to internal server error`() {
        val response = handler.handleDelivery(OtpDeliveryException(IllegalStateException("smtp is down")))

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertEquals(
            Error(code = "OTP_INTERNAL_SERVER_ERROR", message = "Failed to send OTP"),
            response.body,
        )
    }
}
