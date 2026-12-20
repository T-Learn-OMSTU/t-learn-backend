package ru.tlearn.service.model

import java.time.Instant

data class AnswerResult(
    val wordId: Int,
    val status: LearningStatus,
    val stage: Int?,
    val dueAt: Instant?,
)
