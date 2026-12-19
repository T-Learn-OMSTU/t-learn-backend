package ru.tlearn.dal.mapper

import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.dao.model.LearningStatusEntity
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStatus

object LearningMapper {
    fun mapToLearningStatus(status: LearningStatusEntity): LearningStatus =
        when (status) {
            LearningStatusEntity.IN_ROTATION -> LearningStatus.IN_ROTATION
            LearningStatusEntity.KNOWN -> LearningStatus.KNOWN
            LearningStatusEntity.LEARNED -> LearningStatus.LEARNED
        }

    fun mapToEntityStatus(status: LearningStatus): LearningStatusEntity =
        when (status) {
            LearningStatus.IN_ROTATION -> LearningStatusEntity.IN_ROTATION
            LearningStatus.KNOWN -> LearningStatusEntity.KNOWN
            LearningStatus.LEARNED -> LearningStatusEntity.LEARNED
        }

    fun mapToLearningProgress(entity: LearningProgressEntity) =
        LearningProgress(
            status = mapToLearningStatus(entity.status),
            recoveryStep = entity.recoveryStep,
            rotationStage = entity.rotationStage,
            nextReviewAt = entity.nextReviewAt,
            lastReviewedAt = entity.lastReviewedAt,
        )

    fun mapToLearningEntity(
        wordId: Int,
        userId: Int,
        vocabularyId: Int,
        progress: LearningProgress,
    ): LearningProgressEntity =
        LearningProgressEntity(
            wordId = wordId,
            vocabularyId = vocabularyId,
            userId = userId,
            status = mapToEntityStatus(progress.status),
            recoveryStep = progress.recoveryStep,
            rotationStage = progress.rotationStage,
            nextReviewAt = progress.nextReviewAt,
            lastReviewedAt = progress.lastReviewedAt,
        )
}
