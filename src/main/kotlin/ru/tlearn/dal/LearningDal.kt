package ru.tlearn.dal

import ru.tlearn.service.model.LearningProgress
import java.time.Instant

interface LearningDal {
    fun applyAnswer(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
        transition: (LearningProgress?) -> LearningProgress,
    ): LearningProgress

    fun findNextDueProgress(
        userId: Int,
        vocabularyId: Int,
        now: Instant,
    ): Pair<Int, LearningProgress>?

    fun findProgressWordIds(
        userId: Int,
        wordIds: List<Int>,
    ): List<Int>
}
