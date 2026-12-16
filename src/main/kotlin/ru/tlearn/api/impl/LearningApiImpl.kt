package ru.tlearn.api.impl

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import ru.tlearn.api.LearningApi
import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.api.model.Card
import ru.tlearn.api.model.ResetProgressResponse

@RestController
class LearningApiImpl(

) : LearningApi {
    override fun answerLearningWord(wordId: Long, answerRequest: AnswerRequest): ResponseEntity<AnswerResponse> {
        TODO("Not yet implemented")
    }

    override fun getLearningNextCard(): ResponseEntity<Card> {
        TODO("Not yet implemented")
    }

    override fun resetLearningAllProgress(): ResponseEntity<ResetProgressResponse> {
        TODO("Not yet implemented")
    }

    override fun resetLearningVocabularyProgress(vocabularyId: Long): ResponseEntity<ResetProgressResponse> {
        TODO("Not yet implemented")
    }
}