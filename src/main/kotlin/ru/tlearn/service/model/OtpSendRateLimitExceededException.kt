package ru.tlearn.service.model

class OtpSendRateLimitExceededException(
    message: String,
) : RuntimeException(message)
