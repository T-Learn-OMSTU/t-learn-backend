package ru.tlearn.service

import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.Card

interface LearningService {
    fun answerLearningWord(
        wordId: Int,
        userId: Int,
        answerParams: AnswerParams,
    ): AnswerResult

    fun getCard(userId: Int): Card?
}
