package ru.tlearn.api.mapper

import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.service.model.AnswerAction
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.AnswerStatus

object LearningMapper {

    fun mapToAction(action: AnswerRequest.Action): AnswerAction = when (action) {
        AnswerRequest.Action.KNOW -> AnswerAction.KNOW
        AnswerRequest.Action.UNKNOWN -> AnswerAction.UNKNOWN
        AnswerRequest.Action.FORGOT -> AnswerAction.FORGOT
        AnswerRequest.Action.REMEMBERED -> AnswerAction.REMEMBERED
    }

    fun mapToResponseStatus(answerStatus: AnswerStatus): AnswerResponse.Status = when(answerStatus) {
        AnswerStatus.KNOWN -> AnswerResponse.Status.KNOWN
        AnswerStatus.IN_ROTATION -> AnswerResponse.Status.IN_ROTATION
        AnswerStatus.LEARNED -> AnswerResponse.Status.LEARNED
    }

    fun mapAnswerRequestToService(answerRequest: AnswerRequest): AnswerParams =
        AnswerParams(
            action = mapToAction(answerRequest.action),
            expectedStage = answerRequest.expectedStage
        )

    fun mapAnswerServiceToResponse(answerResult: AnswerResult): AnswerResponse =
        AnswerResponse(
            id = answerResult.id,
            status = mapToResponseStatus(answerResult.status),
            stage = answerResult.stage,
            dueAt = answerResult.dueAt,
        )
}