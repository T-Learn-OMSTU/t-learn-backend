package ru.tlearn.dal.impl

import org.springframework.transaction.support.TransactionTemplate
import ru.tlearn.dal.LearningDal
import ru.tlearn.dal.mapper.LearningMapper
import ru.tlearn.dao.LearningDao
import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.service.model.LearningProgress

class LearningDalImpl(
    private val learningDao: LearningDao,
    private val transactionTemplate: TransactionTemplate,
) : LearningDal {
    override fun applyAnswer(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
        transition: (LearningProgress?) -> LearningProgress,
    ): LearningProgress =
        transactionTemplate.execute {
            val saved = saveAnswer(userId, wordId, vocabularyId, transition)
            LearningMapper.mapToLearningProgress(saved)
        }

    private fun saveAnswer(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
        transition: (LearningProgress?) -> LearningProgress,
    ): LearningProgressEntity {
        val current = learningDao.findForUpdate(wordId, userId)

        val updated = transition(current?.let(LearningMapper::mapToLearningProgress))
        val entity = LearningMapper.mapToLearningEntity(wordId, userId, vocabularyId, updated)

        if (current != null) {
            return learningDao.update(entity)
        }

        return learningDao.insert(entity)
            ?: updateAfterInsertConflict(userId, wordId, vocabularyId, transition)
    }

    private fun updateAfterInsertConflict(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
        transition: (LearningProgress?) -> LearningProgress,
    ): LearningProgressEntity {
        val current =
            checkNotNull(learningDao.findForUpdate(wordId, userId)) {
                "user_word_progress row not found after insert conflict"
            }

        val updated = transition(LearningMapper.mapToLearningProgress(current))
        val entity = LearningMapper.mapToLearningEntity(wordId, userId, vocabularyId, updated)

        return learningDao.update(entity)
    }
}
