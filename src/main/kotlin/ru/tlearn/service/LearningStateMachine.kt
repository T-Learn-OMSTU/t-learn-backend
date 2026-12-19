package ru.tlearn.service

import ru.tlearn.service.model.AnswerAction

object LearningStateMachine {

    fun transition(
        current: UserWordProgress?,
        action: AnswerAction,
        expectedStage
    )
}