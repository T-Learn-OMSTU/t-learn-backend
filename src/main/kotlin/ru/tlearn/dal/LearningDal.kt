package ru.tlearn.dal

import ru.tlearn.service.model.LearningProgress

interface LearningDal {
    fun applyAnswer(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
        transition: (LearningProgress?) -> LearningProgress,
    ): LearningProgress
}
