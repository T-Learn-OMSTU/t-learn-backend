package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.UserNotFoundException
import ru.tlearn.service.model.WordNotFoundException
import kotlin.test.assertEquals

class NotFoundExceptionHandlerTest {
    private val handler = NotFoundExceptionHandler()

    @Test
    fun `maps word not found exception to not found`() {
        val response = handler.handleNotFound(WordNotFoundException(42))

        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertEquals(
            Error(code = "NOT_FOUND", message = "Ресурс не найден"),
            response.body,
        )
    }

    @Test
    fun `maps user not found exception to not found`() {
        val response = handler.handleNotFound(UserNotFoundException(7))

        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertEquals(
            Error(code = "NOT_FOUND", message = "Ресурс не найден"),
            response.body,
        )
    }
}
