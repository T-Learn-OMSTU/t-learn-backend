package ru.tlearn.api.impl

import jakarta.servlet.http.HttpServletRequest
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import ru.tlearn.api.model.SendOtpRequest
import ru.tlearn.api.model.SendOtpResponse
import ru.tlearn.service.AuthService
import ru.tlearn.service.model.OtpRateLimitExceededException
import ru.tlearn.service.model.SendOtpResult
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class AuthApiImplTest {
    private val authService = mock(AuthService::class.java)
    private val httpRequest = mock(HttpServletRequest::class.java)

    private val api = AuthApiImpl(authService, httpRequest)

    @Test
    fun `sends otp using request email and remote address`() {
        val result = SendOtpResult(requestId = REQUEST_ID, expiresIn = 300, retryAfter = 60)
        `when`(httpRequest.remoteAddr).thenReturn(IP)
        `when`(authService.sendOtp(EMAIL, IP)).thenReturn(result)

        val response = api.sendOtp(SendOtpRequest(EMAIL))

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(SendOtpResponse(REQUEST_ID, 300, 60), response.body)
        verify(authService).sendOtp(EMAIL, IP)
    }

    @Test
    fun `propagates service exception`() {
        val exception = OtpRateLimitExceededException("Too many requests")
        `when`(httpRequest.remoteAddr).thenReturn(IP)
        doThrow(exception).`when`(authService).sendOtp(EMAIL, IP)

        val thrown = assertFailsWith<OtpRateLimitExceededException> { api.sendOtp(SendOtpRequest(EMAIL)) }

        assertSame(exception, thrown)
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val IP = "203.0.113.7"

        val REQUEST_ID: UUID = UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6")
    }
}
