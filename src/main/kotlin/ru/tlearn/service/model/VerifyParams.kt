package ru.tlearn.service.model

import java.util.UUID

data class VerifyParams(
    val requestId: UUID,
    val code: String,
)
