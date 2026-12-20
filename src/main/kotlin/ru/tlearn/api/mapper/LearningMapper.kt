package ru.tlearn.api.mapper

import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.api.model.Card
import ru.tlearn.api.model.NewCard
import ru.tlearn.api.model.RotationCard
import ru.tlearn.api.model.Word
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningStatus
import ru.tlearn.service.model.TranslationDirection
import ru.tlearn.service.model.Card as ServiceCard
import ru.tlearn.service.model.Word as ServiceWord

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

    fun mapWordServiceToApi(word: ServiceWord): Word =
        Word(
            id = word.id,
            word = word.word,
            transcription = word.transcription,
            translation = word.translation,
            type = Word.Type.valueOf(word.type.name),
        )

    fun mapCardServiceToApi(card: ServiceCard): Card =
        when (card) {
            is ServiceCard.NewCard ->
                NewCard(
                    direction = mapToApiDirection(card.direction),
                    word = mapWordServiceToApi(card.word),
                )

            is ServiceCard.RotationCard ->
                RotationCard(
                    direction = mapToApiDirection(card.direction),
                    word = mapWordServiceToApi(card.word),
                    stage = card.stage,
                    totalStages = card.totalStages,
                    penaltyStep = card.penaltyStep,
                )
        }

    private fun mapToApiDirection(direction: TranslationDirection): Card.Direction =
        when (direction) {
            TranslationDirection.EN_RU -> Card.Direction.EN_RU
            TranslationDirection.RU_EN -> Card.Direction.RU_EN
        }
}
