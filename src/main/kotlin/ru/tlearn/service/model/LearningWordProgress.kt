package ru.tlearn.service.model

data class LearningWordProgress(
    val wordId: Int,
    val vocabularyId: Int,
    val progress: LearningProgress,
)
