package ru.tlearn.api.handler

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.tlearn.api.model.Error
import ru.tlearn.service.model.UserNotFoundException
import ru.tlearn.service.model.WordNotFoundException

@RestControllerAdvice
class NotFoundExceptionHandler {
    @ExceptionHandler(WordNotFoundException::class, UserNotFoundException::class)
    fun handleNotFound(exception: RuntimeException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                Error(
                    code = "NOT_FOUND",
                    message = "Ресурс не найден",
                ),
            )
}
