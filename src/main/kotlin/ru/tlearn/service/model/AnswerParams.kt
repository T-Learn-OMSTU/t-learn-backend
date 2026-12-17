package ru.tlearn.service.model

data class AnswerParams(
    val action: AnswerAction,
    val expectedStage: Int?
)
