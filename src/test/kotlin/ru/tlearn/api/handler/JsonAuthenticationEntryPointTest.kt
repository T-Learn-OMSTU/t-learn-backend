package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.InsufficientAuthenticationException
import tools.jackson.databind.ObjectMapper
import kotlin.test.assertEquals

class JsonAuthenticationEntryPointTest {
    private val objectMapper = ObjectMapper()
    private val entryPoint = JsonAuthenticationEntryPoint(objectMapper)

    private val request = MockHttpServletRequest()
    private val response = MockHttpServletResponse()

    @Test
    fun `writes unauthorized json response`() {
        entryPoint.commence(request, response, InsufficientAuthenticationException("Authentication required"))

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.status)
        assertEquals("application/json;charset=UTF-8", response.contentType)
        assertEquals(
            """{"code":"UNAUTHORIZED","message":"Unauthorized"}""",
            response.contentAsString,
        )
    }
}
