package ru.tlearn.api.handler

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.tlearn.api.model.Error

@RestControllerAdvice
class ValidationExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ResponseEntity<Error> {
        val message =
            exception.bindingResult.fieldErrors
                .firstOrNull()
                ?.defaultMessage
                ?: "Bad request"

        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                Error(
                    code = "VALIDATION_ERROR",
                    message = message,
                ),
            )
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(exception: HttpMessageNotReadableException): ResponseEntity<Error> =
        ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                Error(
                    code = "VALIDATION_ERROR",
                    message = "Malformed request body",
                ),
            )
}
