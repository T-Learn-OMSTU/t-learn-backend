package ru.tlearn.service.impl

import ru.tlearn.dal.LearningDal
import ru.tlearn.service.LearningCardFactory
import ru.tlearn.service.LearningService
import ru.tlearn.service.LearningStateMachine
import ru.tlearn.service.UserLearningService
import ru.tlearn.service.VocabularyLearningService
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.Card
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.TranslationDirection
import ru.tlearn.service.model.WordNotFoundException
import java.time.Clock

class LearningServiceImpl(
    private val vocabularyLearningService: VocabularyLearningService,
    private val userLearningService: UserLearningService,
    private val learningDal: LearningDal,
    private val clock: Clock,
) : LearningService {
    private companion object {
        private const val NEW_WORDS_PAGE_SIZE = 50
    }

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

    override fun getCard(userId: Int): Card? {
        val vocabularyId = userLearningService.getSelectedVocabulary(userId)

        learningDal.findNextDueProgress(userId, vocabularyId, clock.instant())?.let { pairProgress ->

            val (wordId, progress) = pairProgress

            val word = vocabularyLearningService.getWord(wordId)

            return LearningCardFactory.createRotationCard(word, progress, randomDirection())
        }

        return findNewCard(userId, vocabularyId)
    }

    private fun findNewCard(
        userId: Int,
        vocabularyId: Int,
    ): Card? {
        var afterWordId: Int? = null

        while (true) {
            val words =
                vocabularyLearningService.getWords(
                    vocabularyId = vocabularyId,
                    afterWordId = afterWordId,
                    limit = NEW_WORDS_PAGE_SIZE,
                )

            if (words.isEmpty()) {
                return null
            }

            val wordIdsWithProgress =
                learningDal.findProgressWordIds(
                    userId = userId,
                    wordIds = words.map { it.id },
                )

            val newWord =
                words.firstOrNull { word ->
                    word.id !in wordIdsWithProgress
                }

            if (newWord != null) {
                return LearningCardFactory.createNewCard(newWord, TranslationDirection.EN_RU)
            }
            afterWordId = words.last().id
        }
    }

    private fun validateWordBelongsToVocabulary(
        wordId: Int,
        vocabularyId: Int,
    ) {
        if (!vocabularyLearningService.isWordBelongsToVocabulary(wordId, vocabularyId)) {
            throw WordNotFoundException(wordId)
        }
    }

    private fun randomDirection(): TranslationDirection = TranslationDirection.entries.random()
}
