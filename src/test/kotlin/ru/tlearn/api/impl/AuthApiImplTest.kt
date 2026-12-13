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
import ru.tlearn.api.model.VerifyRequest
import ru.tlearn.api.model.VerifyResponse
import ru.tlearn.service.AuthService
import ru.tlearn.service.model.OtpSendRateLimitExceededException
import ru.tlearn.service.model.SendOtpResult
import ru.tlearn.service.model.VerifyParams
import ru.tlearn.service.model.VerifyResult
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
        val exception = OtpSendRateLimitExceededException("Too many requests")
        `when`(httpRequest.remoteAddr).thenReturn(IP)
        doThrow(exception).`when`(authService).sendOtp(EMAIL, IP)

        val thrown = assertFailsWith<OtpSendRateLimitExceededException> { api.sendOtp(SendOtpRequest(EMAIL)) }

        assertSame(exception, thrown)
    }

    @Test
    fun `verifies otp and returns no-store token response`() {
        val result = VerifyResult(accessToken = TOKEN, expiresIn = 3600, tokenType = "Bearer")
        `when`(authService.verify(VerifyParams(REQUEST_ID, CODE))).thenReturn(result)

        val response = api.verifyOtp(VerifyRequest(REQUEST_ID, CODE))

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            VerifyResponse(
                accessToken = TOKEN,
                tokenType = VerifyResponse.TokenType.Bearer,
                expiresIn = 3600,
            ),
            response.body,
        )
        assertEquals("no-store", response.headers.cacheControl)
        verify(authService).verify(VerifyParams(REQUEST_ID, CODE))
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val IP = "203.0.113.7"
        const val CODE = "123456"
        const val TOKEN = "opaque-token"

        val REQUEST_ID: UUID = UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6")
    }
}
