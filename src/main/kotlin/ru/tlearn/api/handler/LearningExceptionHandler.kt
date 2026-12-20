package ru.tlearn.api.handler

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningStageConflictException

@RestControllerAdvice
class LearningExceptionHandler {
    @ExceptionHandler(LearningActionNotAllowedException::class)
    fun handleActionNotAllowed(exception: LearningActionNotAllowedException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                Error(
                    code = "LEARNING_ACTION_NOT_ALLOWED",
                    message = "Действие недопустимо для текущего состояния слова",
                ),
            )

    @ExceptionHandler(LearningStageConflictException::class)
    fun handleStageConflict(exception: LearningStageConflictException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(
                Error(
                    code = "LEARNING_STAGE_CONFLICT",
                    message = "Состояние слова изменилось, запросите карточку заново",
                ),
            )
}
