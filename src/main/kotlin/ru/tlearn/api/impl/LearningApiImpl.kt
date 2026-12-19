package ru.tlearn.api.impl

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import ru.tlearn.api.LearningApi
import ru.tlearn.api.mapper.LearningMapper.mapAnswerRequestToService
import ru.tlearn.api.mapper.LearningMapper.mapAnswerServiceToResponse
import ru.tlearn.api.mapper.LearningMapper.mapCardServiceToApi
import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.api.model.Card
import ru.tlearn.api.model.ResetProgressResponse
import ru.tlearn.api.security.SecurityContextHelper
import ru.tlearn.service.LearningService

@RestController
class LearningApiImpl(
    private val learningService: LearningService,
) : LearningApi {
    override fun answerLearningWord(
        wordId: Int,
        answerRequest: AnswerRequest,
    ): ResponseEntity<AnswerResponse> {
        val userId = SecurityContextHelper.currentUserId()
        val result = learningService.answerLearningWord(wordId, userId, mapAnswerRequestToService(answerRequest))

        return ResponseEntity.ok(mapAnswerServiceToResponse(result))
    }

    override fun getLearningNextCard(): ResponseEntity<Card> {
        val userId = SecurityContextHelper.currentUserId()
        val result = learningService.getCard(userId) ?: return ResponseEntity.noContent().build()

        return ResponseEntity.ok(mapCardServiceToApi(result))
    }

    override fun resetLearningAllProgress(): ResponseEntity<ResetProgressResponse> {
        TODO("Not yet implemented")
    }

    override fun resetLearningVocabularyProgress(vocabularyId: Int): ResponseEntity<ResetProgressResponse> {
        TODO("Not yet implemented")
    }
}
