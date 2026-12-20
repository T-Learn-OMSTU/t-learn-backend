package ru.tlearn.dao.model

import java.time.Instant

data class LearningProgressEntity(
    val id: Int? = null,
    val userId: Int,
    val wordId: Int,
    val vocabularyId: Int,
    val status: LearningStatusEntity,
    val recoveryStep: Int?,
    val rotationStage: Int?,
    val nextReviewAt: Instant?,
    val lastReviewedAt: Instant?,
)
