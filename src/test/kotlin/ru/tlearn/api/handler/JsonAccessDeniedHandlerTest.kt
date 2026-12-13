package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.access.AccessDeniedException
import tools.jackson.databind.ObjectMapper
import kotlin.test.assertEquals

class JsonAccessDeniedHandlerTest {
    private val objectMapper = ObjectMapper()
    private val handler = JsonAccessDeniedHandler(objectMapper)

    private val request = MockHttpServletRequest()
    private val response = MockHttpServletResponse()

    @Test
    fun `writes forbidden json response`() {
        handler.handle(request, response, AccessDeniedException("Access denied"))

        assertEquals(HttpStatus.FORBIDDEN.value(), response.status)
        assertEquals("application/json;charset=UTF-8", response.contentType)
        assertEquals(
            """{"code":"FORBIDDEN","message":"Forbidden"}""",
            response.contentAsString,
        )
    }
}
