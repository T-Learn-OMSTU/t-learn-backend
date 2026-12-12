package ru.tlearn.service.model

class OtpDeliveryException(
    cause: Throwable,
) : RuntimeException("Failed to send OTP", cause)
