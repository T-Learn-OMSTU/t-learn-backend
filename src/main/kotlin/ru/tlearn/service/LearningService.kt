package ru.tlearn.service

import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult

interface LearningService {
    fun answerLearningWord(
        wordId: Long,
        answerRequest: AnswerParams,
    ): AnswerResult
}
