package ru.tlearn.service.model

import java.time.Instant

data class LearningProgress(
    val status: LearningStatus,
    val recoveryStep: Int?,
    val rotationStage: Int?,
    val nextReviewAt: Instant?,
    val lastReviewedAt: Instant?,
)
