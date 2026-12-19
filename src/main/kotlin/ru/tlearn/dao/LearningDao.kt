package ru.tlearn.dao

import ru.tlearn.dao.model.LearningProgressEntity
import java.time.Instant

interface LearningDao {
    fun findForUpdate(
        wordId: Int,
        userId: Int,
    ): LearningProgressEntity?

    fun insert(entity: LearningProgressEntity): LearningProgressEntity?

    fun update(entity: LearningProgressEntity): LearningProgressEntity

    fun findNextDueProgress(
        userId: Int,
        vocabularyId: Int,
        now: Instant,
    ): LearningProgressEntity?

    fun findProgressWordIds(
        userId: Int,
        wordIds: List<Int>,
    ): List<Int>
}
