package ru.tlearn.service.model

class OtpRateLimitExceededException(
    message: String,
) : RuntimeException(message)
