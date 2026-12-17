package ru.tlearn.service.model

import java.time.OffsetDateTime

data class AnswerResult(
    val id: Long,
    val status: AnswerStatus,
    val stage: Int,
    val dueAt: OffsetDateTime?,
)
