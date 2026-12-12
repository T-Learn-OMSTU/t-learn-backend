package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.OtpDeliveryException
import ru.tlearn.service.model.OtpExpiredException
import ru.tlearn.service.model.OtpInvalidException
import ru.tlearn.service.model.OtpSendRateLimitExceededException
import ru.tlearn.service.model.OtpVerifyRateLimitExceededException
import kotlin.test.assertEquals

class AuthExceptionHandlerTest {
    private val handler = AuthExceptionHandler()

    @Test
    fun `maps send rate limit exception to too many requests`() {
        val response = handler.handleSendRateLimit(OtpSendRateLimitExceededException("Too many requests"))

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.statusCode)
        assertEquals(
            Error(code = "SEND_OTP_RATE_LIMIT_EXCEEDED", message = "Too many requests"),
            response.body,
        )
    }

    @Test
    fun `maps verify rate limit exception to too many requests`() {
        val response = handler.handleVerifyRateLimit(OtpVerifyRateLimitExceededException("Too many attempts"))

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.statusCode)
        assertEquals(
            Error(code = "VERIFY_RATE_LIMIT_EXCEEDED", message = "Too many attempts"),
            response.body,
        )
    }

    @Test
    fun `maps expired otp to unauthorized`() {
        val response = handler.handleExpired(OtpExpiredException("Expired"))

        assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
        assertEquals(
            Error(
                code = "VERIFY_INVALID_OTP",
                message = "Неверный или просроченный код подтверждения",
            ),
            response.body,
        )
    }

    @Test
    fun `maps invalid otp to unauthorized`() {
        val response = handler.handleInvalid(OtpInvalidException("Invalid code"))

        assertEquals(HttpStatus.UNAUTHORIZED, response.statusCode)
        assertEquals(
            Error(
                code = "VERIFY_INVALID_OTP",
                message = "Неверный или просроченный код подтверждения",
            ),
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
