package ru.tlearn.api.handler

import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningStageConflictException
import kotlin.test.assertEquals

class LearningExceptionHandlerTest {
    private val handler = LearningExceptionHandler()

    @Test
    fun `maps action not allowed exception to conflict`() {
        val response = handler.handleActionNotAllowed(LearningActionNotAllowedException())

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals(
            Error(
                code = "LEARNING_ACTION_NOT_ALLOWED",
                message = "Действие недопустимо для текущего состояния слова",
            ),
            response.body,
        )
    }

    @Test
    fun `maps stage conflict exception to conflict`() {
        val response = handler.handleStageConflict(LearningStageConflictException())

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertEquals(
            Error(
                code = "LEARNING_STAGE_CONFLICT",
                message = "Состояние слова изменилось, запросите карточку заново",
            ),
            response.body,
        )
    }
}
