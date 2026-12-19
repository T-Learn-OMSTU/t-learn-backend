package ru.tlearn.dao

import ru.tlearn.dao.model.LearningProgressEntity

interface LearningDao {
    fun findForUpdate(
        wordId: Int,
        userId: Int,
    ): LearningProgressEntity?

    fun insert(entity: LearningProgressEntity): LearningProgressEntity?

    fun update(entity: LearningProgressEntity): LearningProgressEntity
}
