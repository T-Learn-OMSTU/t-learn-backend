package ru.tlearn.service

import ru.tlearn.service.model.Card
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStatus
import ru.tlearn.service.model.TranslationDirection
import ru.tlearn.service.model.Word

object LearningCardFactory {
    fun createRotationCard(
        word: Word,
        progress: LearningProgress,
        direction: TranslationDirection,
    ): Card.RotationCard {
        require(progress.status == LearningStatus.IN_ROTATION) {
            "rotation card requires IN_ROTATION progress"
        }

        return Card.RotationCard(
            word = word,
            direction = direction,
            stage =
                requireNotNull(progress.rotationStage) {
                    "rotation stage is null for IN_ROTATION"
                },
            penaltyStep =
                requireNotNull(progress.recoveryStep) {
                    "recovery step is null for IN_RECOVERY"
                },
        )
    }

    fun createNewCard(
        word: Word,
        direction: TranslationDirection,
    ): Card.NewCard =
        Card.NewCard(
            word = word,
            direction = direction,
        )
}
