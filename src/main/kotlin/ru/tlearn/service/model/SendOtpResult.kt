package ru.tlearn.service.model

import java.util.UUID

data class SendOtpResult(
    val requestId: UUID,
    val expiresIn: Int,
    val retryAfter: Int,
)
