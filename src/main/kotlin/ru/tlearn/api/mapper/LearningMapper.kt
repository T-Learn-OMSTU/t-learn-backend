package ru.tlearn.api.mapper

import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningStatus

object LearningMapper {
    fun mapToAction(action: AnswerRequest.Action): LearningAction =
        when (action) {
            AnswerRequest.Action.KNOW -> LearningAction.KNOW
            AnswerRequest.Action.UNKNOWN -> LearningAction.UNKNOWN
            AnswerRequest.Action.FORGOT -> LearningAction.FORGOT
            AnswerRequest.Action.REMEMBERED -> LearningAction.REMEMBERED
        }

    fun mapToResponseStatus(answerStatus: LearningStatus): AnswerResponse.Status =
        when (answerStatus) {
            LearningStatus.KNOWN -> AnswerResponse.Status.KNOWN
            LearningStatus.IN_ROTATION -> AnswerResponse.Status.IN_ROTATION
            LearningStatus.LEARNED -> AnswerResponse.Status.LEARNED
        }

    fun mapAnswerRequestToService(answerRequest: AnswerRequest): AnswerParams =
        AnswerParams(
            action = mapToAction(answerRequest.action),
            expectedStage = answerRequest.expectedStage,
        )

    fun mapAnswerServiceToResponse(answerResult: AnswerResult): AnswerResponse =
        AnswerResponse(
            wordId = answerResult.wordId,
            status = mapToResponseStatus(answerResult.status),
            stage = answerResult.stage,
            dueAt = answerResult.dueAt,
        )
}
