package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.mock.http.MockHttpInputMessage
import ru.tlearn.api.model.Error
import kotlin.test.assertEquals

class ValidationExceptionHandlerTest {
    private val handler = ValidationExceptionHandler()

    @Test
    fun `maps unreadable request body to bad request`() {
        val exception = HttpMessageNotReadableException("Malformed JSON", MockHttpInputMessage(ByteArray(0)))

        val response = handler.handleUnreadable(exception)

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(
            Error(code = "VALIDATION_ERROR", message = "Malformed request body"),
            response.body,
        )
    }
}
