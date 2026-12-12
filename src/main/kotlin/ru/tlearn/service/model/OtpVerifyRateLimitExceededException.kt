package ru.tlearn.service.model

class OtpVerifyRateLimitExceededException(
    message: String,
) : RuntimeException(message)
