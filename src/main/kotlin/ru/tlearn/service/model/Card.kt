package ru.tlearn.service.model

sealed interface Card {
    val word: Word
    val direction: TranslationDirection

    data class NewCard(
        override val word: Word,
        override val direction: TranslationDirection,
    ) : Card

    data class RotationCard(
        override val word: Word,
        override val direction: TranslationDirection,
        val stage: Int,
        val totalStages: Int = LearningStage.MAX,
        val penaltyStep: Int,
    ) : Card
}
