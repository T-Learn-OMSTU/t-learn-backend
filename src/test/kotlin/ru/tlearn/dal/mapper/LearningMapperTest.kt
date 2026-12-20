package ru.tlearn.dal.mapper

import org.junit.jupiter.api.Test
import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.dao.model.LearningStatusEntity
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStatus
import java.time.Instant
import kotlin.test.assertEquals

class LearningMapperTest {
    @Test
    fun `maps statuses between entity and domain`() {
        assertEquals(LearningStatus.IN_ROTATION, LearningMapper.mapToLearningStatus(LearningStatusEntity.IN_ROTATION))
        assertEquals(LearningStatus.KNOWN, LearningMapper.mapToLearningStatus(LearningStatusEntity.KNOWN))
        assertEquals(LearningStatus.LEARNED, LearningMapper.mapToLearningStatus(LearningStatusEntity.LEARNED))

        assertEquals(LearningStatusEntity.IN_ROTATION, LearningMapper.mapToEntityStatus(LearningStatus.IN_ROTATION))
        assertEquals(LearningStatusEntity.KNOWN, LearningMapper.mapToEntityStatus(LearningStatus.KNOWN))
        assertEquals(LearningStatusEntity.LEARNED, LearningMapper.mapToEntityStatus(LearningStatus.LEARNED))
    }

    @Test
    fun `maps progress entity to domain`() {
        val entity =
            LearningProgressEntity(
                id = 10,
                userId = USER_ID,
                wordId = WORD_ID,
                vocabularyId = VOCABULARY_ID,
                status = LearningStatusEntity.IN_ROTATION,
                recoveryStep = 2,
                rotationStage = 4,
                nextReviewAt = NEXT_REVIEW_AT,
                lastReviewedAt = LAST_REVIEWED_AT,
            )

        assertEquals(
            LearningProgress(
                status = LearningStatus.IN_ROTATION,
                recoveryStep = 2,
                rotationStage = 4,
                nextReviewAt = NEXT_REVIEW_AT,
                lastReviewedAt = LAST_REVIEWED_AT,
            ),
            LearningMapper.mapToLearningProgress(entity),
        )
    }

    @Test
    fun `maps domain progress to entity for word user and vocabulary`() {
        val progress =
            LearningProgress(
                status = LearningStatus.LEARNED,
                recoveryStep = null,
                rotationStage = 6,
                nextReviewAt = null,
                lastReviewedAt = LAST_REVIEWED_AT,
            )

        assertEquals(
            LearningProgressEntity(
                id = null,
                userId = USER_ID,
                wordId = WORD_ID,
                vocabularyId = VOCABULARY_ID,
                status = LearningStatusEntity.LEARNED,
                recoveryStep = null,
                rotationStage = 6,
                nextReviewAt = null,
                lastReviewedAt = LAST_REVIEWED_AT,
            ),
            LearningMapper.mapToLearningEntity(WORD_ID, USER_ID, VOCABULARY_ID, progress),
        )
    }

    private companion object {
        const val USER_ID = 7
        const val WORD_ID = 67
        const val VOCABULARY_ID = 3

        val NEXT_REVIEW_AT: Instant = Instant.parse("2026-01-22T12:00:00Z")
        val LAST_REVIEWED_AT: Instant = Instant.parse("2026-01-15T12:00:00Z")
    }
}
