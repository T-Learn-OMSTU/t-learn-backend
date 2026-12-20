package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import ru.tlearn.dal.LearningDal
import ru.tlearn.service.impl.LearningServiceImpl
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.Card
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStageConflictException
import ru.tlearn.service.model.LearningStatus
import ru.tlearn.service.model.TranslationDirection
import ru.tlearn.service.model.UserNotFoundException
import ru.tlearn.service.model.Word
import ru.tlearn.service.model.WordNotFoundException
import ru.tlearn.service.model.WordType
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.stream.Stream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class LearningServiceImplTest {
    private val vocabularyLearningService = mock<VocabularyLearningService>()
    private val userLearningService = mock<UserLearningService>()
    private val learningDal = mock<LearningDal>()
    private val clock = MutableClock(NOW)
    private val service =
        LearningServiceImpl(
            vocabularyLearningService = vocabularyLearningService,
            userLearningService = userLearningService,
            learningDal = learningDal,
            clock = clock,
        )

    @Test
    fun `fails with word not found before loading user vocabulary or saving progress`() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenThrow(WordNotFoundException(WORD_ID))

        assertFailsWith<WordNotFoundException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, null))
        }

        verifyNoInteractions(userLearningService, learningDal)
    }

    @Test
    fun `propagates missing selected vocabulary`() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenThrow(UserNotFoundException(USER_ID))

        assertFailsWith<UserNotFoundException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, null))
        }

        verifyNoInteractions(learningDal)
    }

    @Test
    fun `new word UNKNOWN starts rotation from stage one`() {
        stubWordAndVocabulary()
        stubTransitionFor(null)

        val result = service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, null))

        assertEquals(
            AnswerResult(
                wordId = WORD_ID,
                status = LearningStatus.IN_ROTATION,
                stage = 1,
                dueAt = NOW.plus(Duration.ofMinutes(5)),
            ),
            result,
        )
        verify(vocabularyLearningService).isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)
        verify(learningDal).applyAnswer(eq(USER_ID), eq(WORD_ID), eq(VOCABULARY_ID), any())
    }

    @Test
    fun `new word KNOW marks word known`() {
        stubWordAndVocabulary()
        stubTransitionFor(null)

        val result = service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.KNOW, null))

        assertEquals(
            AnswerResult(wordId = WORD_ID, status = LearningStatus.KNOWN, stage = null, dueAt = null),
            result,
        )
    }

    @ParameterizedTest
    @EnumSource(value = LearningAction::class, names = ["REMEMBERED", "FORGOT"])
    fun `new word rejects rotation actions`(action: LearningAction) {
        stubWordAndVocabulary()
        stubTransitionFor(null)

        assertFailsWith<LearningActionNotAllowedException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(action, null))
        }
    }

    @Test
    fun `new word with expected stage fails with stage conflict`() {
        stubWordAndVocabulary()
        stubTransitionFor(null)

        assertFailsWith<LearningStageConflictException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, 1))
        }
    }

    @Test
    fun `new word outside selected vocabulary is treated as not found`() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
        whenever(vocabularyLearningService.isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)).thenReturn(false)
        stubTransitionFor(null)

        assertFailsWith<WordNotFoundException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, null))
        }
    }

    @Test
    fun `existing rotation word advances without vocabulary membership check`() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(OTHER_VOCABULARY_ID)
        stubTransitionFor(
            inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60)),
            vocabularyId = OTHER_VOCABULARY_ID,
        )

        val result =
            service.answerLearningWord(
                WORD_ID,
                USER_ID,
                AnswerParams(LearningAction.REMEMBERED, expectedStage = 3),
            )

        assertEquals(
            AnswerResult(
                wordId = WORD_ID,
                status = LearningStatus.IN_ROTATION,
                stage = 4,
                dueAt = NOW.plus(Duration.ofDays(7)),
            ),
            result,
        )
        verify(vocabularyLearningService, never()).isWordBelongsToVocabulary(any(), any())
        verify(learningDal).applyAnswer(eq(USER_ID), eq(WORD_ID), eq(OTHER_VOCABULARY_ID), any())
    }

    @Test
    fun `existing rotation word with mismatched expected stage fails with stage conflict`() {
        stubExistingWord()
        stubTransitionFor(inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60)))

        assertFailsWith<LearningStageConflictException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.REMEMBERED, expectedStage = 4))
        }
    }

    @Test
    fun `existing rotation word without expected stage fails with stage conflict`() {
        stubExistingWord()
        stubTransitionFor(inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60)))

        assertFailsWith<LearningStageConflictException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.REMEMBERED, expectedStage = null))
        }
    }

    @Test
    fun `existing rotation word before next review is rejected`() {
        stubExistingWord()
        stubTransitionFor(inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(1)))

        assertFailsWith<LearningActionNotAllowedException> {
            service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.REMEMBERED, expectedStage = 3))
        }
    }

    @ParameterizedTest
    @MethodSource("terminalProgressStates")
    fun `word in terminal status rejects answer`(progress: LearningProgress) {
        stubExistingWord()
        stubTransitionFor(progress)

        assertFailsWith<LearningActionNotAllowedException> {
            service.answerLearningWord(
                WORD_ID,
                USER_ID,
                AnswerParams(LearningAction.REMEMBERED, expectedStage = progress.rotationStage),
            )
        }
    }

    @Test
    fun `REMEMBERED at final stage marks word learned and keeps stage`() {
        stubExistingWord()
        stubTransitionFor(inRotation(stage = 6, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60)))

        val result =
            service.answerLearningWord(
                WORD_ID,
                USER_ID,
                AnswerParams(LearningAction.REMEMBERED, expectedStage = 6),
            )

        assertEquals(
            AnswerResult(wordId = WORD_ID, status = LearningStatus.LEARNED, stage = 6, dueAt = null),
            result,
        )
    }

    @Test
    fun `uses time captured when transition is applied`() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
        whenever(vocabularyLearningService.isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)).thenAnswer {
            clock.advanceBy(Duration.ofHours(1))
            true
        }
        stubTransitionFor(null)

        val result = service.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.UNKNOWN, null))

        assertEquals(NOW.plus(Duration.ofHours(1)).plus(Duration.ofMinutes(5)), result.dueAt)
    }

    @Test
    fun `returns rotation card for due progress without loading new words`() {
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
        val progress = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60))
        whenever(learningDal.findNextDueProgress(USER_ID, VOCABULARY_ID, NOW)).thenReturn(WORD_ID to progress)
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)

        val card = service.getCard(USER_ID)

        val rotationCard = assertIs<Card.RotationCard>(card)
        assertEquals(WORD, rotationCard.word)
        assertEquals(3, rotationCard.stage)
        assertEquals(0, rotationCard.penaltyStep)
        verify(vocabularyLearningService, never()).getWords(any(), anyOrNull(), any())
        verify(learningDal, never()).findProgressWordIds(any(), any())
    }

    @Test
    fun `returns new card for first word without progress`() {
        stubNoDueProgress()
        val wordWithProgress = word(1)
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, null, NEW_WORDS_PAGE_SIZE))
            .thenReturn(listOf(wordWithProgress, WORD))
        whenever(learningDal.findProgressWordIds(USER_ID, listOf(1, WORD_ID))).thenReturn(listOf(1))

        val card = service.getCard(USER_ID)

        assertEquals(Card.NewCard(WORD, TranslationDirection.EN_RU), card)
    }

    @Test
    fun `loads next page when all words on page have progress`() {
        stubNoDueProgress()
        val firstWord = word(1)
        val secondWord = word(2)
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, null, NEW_WORDS_PAGE_SIZE))
            .thenReturn(listOf(firstWord, secondWord))
        whenever(learningDal.findProgressWordIds(USER_ID, listOf(1, 2))).thenReturn(listOf(1, 2))
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, 2, NEW_WORDS_PAGE_SIZE))
            .thenReturn(listOf(WORD))
        whenever(learningDal.findProgressWordIds(USER_ID, listOf(WORD_ID))).thenReturn(emptyList())

        val card = service.getCard(USER_ID)

        assertEquals(Card.NewCard(WORD, TranslationDirection.EN_RU), card)
        verify(vocabularyLearningService).getWords(VOCABULARY_ID, 2, NEW_WORDS_PAGE_SIZE)
    }

    @Test
    fun `returns null when vocabulary has no words`() {
        stubNoDueProgress()
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, null, NEW_WORDS_PAGE_SIZE))
            .thenReturn(emptyList())

        assertNull(service.getCard(USER_ID))

        verify(learningDal, never()).findProgressWordIds(any(), any())
    }

    @Test
    fun `returns null when all words have progress`() {
        stubNoDueProgress()
        val firstWord = word(1)
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, null, NEW_WORDS_PAGE_SIZE))
            .thenReturn(listOf(firstWord))
        whenever(learningDal.findProgressWordIds(USER_ID, listOf(1))).thenReturn(listOf(1))
        whenever(vocabularyLearningService.getWords(VOCABULARY_ID, 1, NEW_WORDS_PAGE_SIZE))
            .thenReturn(emptyList())

        assertNull(service.getCard(USER_ID))
    }

    private fun stubNoDueProgress() {
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
        whenever(learningDal.findNextDueProgress(USER_ID, VOCABULARY_ID, NOW)).thenReturn(null)
    }

    private fun stubWordAndVocabulary() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
        whenever(vocabularyLearningService.isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)).thenReturn(true)
    }

    private fun stubExistingWord() {
        whenever(vocabularyLearningService.getWord(WORD_ID)).thenReturn(WORD)
        whenever(userLearningService.getSelectedVocabulary(USER_ID)).thenReturn(VOCABULARY_ID)
    }

    private fun stubTransitionFor(
        current: LearningProgress?,
        vocabularyId: Int = VOCABULARY_ID,
    ) {
        whenever(learningDal.applyAnswer(eq(USER_ID), eq(WORD_ID), eq(vocabularyId), any()))
            .thenAnswer { invocation ->
                val transition = invocation.getArgument<(LearningProgress?) -> LearningProgress>(3)
                transition(current)
            }
    }

    private class MutableClock(
        private var current: Instant,
    ) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this

        override fun instant(): Instant = current

        fun advanceBy(duration: Duration) {
            current = current.plus(duration)
        }
    }

    private companion object {
        const val USER_ID = 7
        const val WORD_ID = 67
        const val VOCABULARY_ID = 3
        const val OTHER_VOCABULARY_ID = 4
        const val NEW_WORDS_PAGE_SIZE = 50

        val NOW: Instant = Instant.parse("2026-01-15T12:00:00Z")
        val OLD_REVIEWED_AT: Instant = Instant.parse("2025-12-15T12:00:00Z")

        val WORD =
            Word(
                id = WORD_ID,
                word = "feel",
                transcription = "fiːl",
                translation = "чувствовать",
                type = WordType.VERB,
            )

        fun word(id: Int): Word = WORD.copy(id = id, word = "word$id")

        fun inRotation(
            stage: Int,
            recoveryStep: Int,
            nextReviewAt: Instant,
        ): LearningProgress =
            LearningProgress(
                status = LearningStatus.IN_ROTATION,
                recoveryStep = recoveryStep,
                rotationStage = stage,
                nextReviewAt = nextReviewAt,
                lastReviewedAt = OLD_REVIEWED_AT,
            )

        @JvmStatic
        fun terminalProgressStates(): Stream<LearningProgress> =
            Stream.of(
                LearningProgress(
                    status = LearningStatus.KNOWN,
                    recoveryStep = null,
                    rotationStage = null,
                    nextReviewAt = null,
                    lastReviewedAt = OLD_REVIEWED_AT,
                ),
                LearningProgress(
                    status = LearningStatus.LEARNED,
                    recoveryStep = null,
                    rotationStage = 6,
                    nextReviewAt = null,
                    lastReviewedAt = OLD_REVIEWED_AT,
                ),
            )
    }
}
