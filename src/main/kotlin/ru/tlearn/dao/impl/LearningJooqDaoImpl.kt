package ru.tlearn.dao.impl

import org.jooq.DSLContext
import ru.tlearn.dao.LearningDao
import ru.tlearn.dao.mapper.LearningJooqMapper
import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.jooq.tables.references.USER_WORD_PROGRESS

class LearningJooqDaoImpl(
    private val dsl: DSLContext,
) : LearningDao {
    override fun findForUpdate(
        wordId: Int,
        userId: Int,
    ): LearningProgressEntity? =
        dsl
            .selectFrom(USER_WORD_PROGRESS)
            .where(USER_WORD_PROGRESS.USER_ID.eq(userId))
            .and(USER_WORD_PROGRESS.WORD_ID.eq(wordId))
            .forUpdate()
            .fetchOne()
            ?.let(LearningJooqMapper::mapToLearningEntity)

    override fun insert(entity: LearningProgressEntity): LearningProgressEntity? {
        val nextReviewAt = LearningJooqMapper.mapToOffsetDateTime(entity.nextReviewAt)
        val lastReviewedAt = LearningJooqMapper.mapToOffsetDateTime(entity.lastReviewedAt)

        return dsl
            .insertInto(USER_WORD_PROGRESS)
            .set(USER_WORD_PROGRESS.USER_ID, entity.userId)
            .set(USER_WORD_PROGRESS.WORD_ID, entity.wordId)
            .set(USER_WORD_PROGRESS.VOCABULARY_ID, entity.vocabularyId)
            .set(USER_WORD_PROGRESS.STATUS, LearningJooqMapper.mapToStatus(entity.status))
            .set(USER_WORD_PROGRESS.NEXT_REVIEW_AT, nextReviewAt)
            .set(USER_WORD_PROGRESS.LAST_REVIEWED_AT, lastReviewedAt)
            .set(USER_WORD_PROGRESS.ROTATION_STAGE, entity.rotationStage)
            .set(USER_WORD_PROGRESS.RECOVERY_STEP, entity.recoveryStep)
            .onConflict(USER_WORD_PROGRESS.USER_ID, USER_WORD_PROGRESS.WORD_ID)
            .doNothing()
            .returning()
            .fetchOne()
            ?.let(LearningJooqMapper::mapToLearningEntity)
    }

    override fun update(entity: LearningProgressEntity): LearningProgressEntity {
        val nextReviewAt = LearningJooqMapper.mapToOffsetDateTime(entity.nextReviewAt)
        val lastReviewedAt = LearningJooqMapper.mapToOffsetDateTime(entity.lastReviewedAt)

        return dsl
            .update(USER_WORD_PROGRESS)
            .set(USER_WORD_PROGRESS.STATUS, LearningJooqMapper.mapToStatus(entity.status))
            .set(USER_WORD_PROGRESS.NEXT_REVIEW_AT, nextReviewAt)
            .set(USER_WORD_PROGRESS.LAST_REVIEWED_AT, lastReviewedAt)
            .set(USER_WORD_PROGRESS.ROTATION_STAGE, entity.rotationStage)
            .set(USER_WORD_PROGRESS.RECOVERY_STEP, entity.recoveryStep)
            .where(USER_WORD_PROGRESS.USER_ID.eq(entity.userId))
            .and(USER_WORD_PROGRESS.WORD_ID.eq(entity.wordId))
            .returning()
            .fetchOne()
            ?.let(LearningJooqMapper::mapToLearningEntity)
            ?: error("Failed to update user_word_progress")
    }
}
