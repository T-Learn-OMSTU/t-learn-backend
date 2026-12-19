package ru.tlearn.service.impl

import ru.tlearn.dal.LearningDal
import ru.tlearn.service.LearningService
import ru.tlearn.service.LearningStateMachine
import ru.tlearn.service.UserLearningService
import ru.tlearn.service.VocabularyLearningService
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.WordNotFoundException
import java.time.Clock

class LearningServiceImpl(
    private val vocabularyLearningService: VocabularyLearningService,
    private val userLearningService: UserLearningService,
    private val learningDal: LearningDal,
    private val clock: Clock,
) : LearningService {
    override fun answerLearningWord(
        wordId: Int,
        userId: Int,
        answerParams: AnswerParams,
    ): AnswerResult {
        vocabularyLearningService.getWord(wordId)

        val vocabularyId = userLearningService.getSelectedVocabulary(userId)
        val transition: (LearningProgress?) -> LearningProgress = { current ->
            if (current == null) {
                validateWordBelongsToVocabulary(wordId, vocabularyId)
            }

            LearningStateMachine.transition(
                current = current,
                action = answerParams.action,
                expectedStage = answerParams.expectedStage,
                now = clock.instant(),
            )
        }

        val progress = learningDal.applyAnswer(userId, wordId, vocabularyId, transition)

        return AnswerResult(
            wordId = wordId,
            status = progress.status,
            stage = progress.rotationStage,
            dueAt = progress.nextReviewAt,
        )
    }

    private fun validateWordBelongsToVocabulary(
        wordId: Int,
        vocabularyId: Int,
    ) {
        if (!vocabularyLearningService.isWordBelongsToVocabulary(wordId, vocabularyId)) {
            throw WordNotFoundException(wordId)
        }
    }
}
