package ru.tlearn.dao.model

import java.util.UUID

data class OtpEntity(
    val requestId: UUID,
    val email: String,
    val codeHash: String,
)
