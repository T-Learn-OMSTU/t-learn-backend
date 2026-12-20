package ru.tlearn.api.impl

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.api.model.Card
import ru.tlearn.api.model.NewCard
import ru.tlearn.api.model.RotationCard
import ru.tlearn.api.model.Word
import ru.tlearn.service.LearningService
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningStageConflictException
import ru.tlearn.service.model.LearningStatus
import ru.tlearn.service.model.TranslationDirection
import ru.tlearn.service.model.WordType
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import ru.tlearn.service.model.Card as ServiceCard
import ru.tlearn.service.model.Word as ServiceWord

class LearningApiImplTest {
    private val learningService = mock<LearningService>()
    private val api = LearningApiImpl(learningService)

    @BeforeEach
    fun setUp() {
        authenticate(USER_ID)
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `answers word for authenticated user and maps response`() {
        val dueAt = Instant.parse("2026-01-15T13:00:00Z")
        val result = AnswerResult(WORD_ID, LearningStatus.IN_ROTATION, stage = 3, dueAt = dueAt)
        whenever(learningService.answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.REMEMBERED, 3)))
            .thenReturn(result)

        val response = api.answerLearningWord(WORD_ID, AnswerRequest(AnswerRequest.Action.REMEMBERED, 3))

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            AnswerResponse(
                wordId = WORD_ID,
                status = AnswerResponse.Status.IN_ROTATION,
                stage = 3,
                dueAt = dueAt,
            ),
            response.body,
        )
        verify(learningService).answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.REMEMBERED, 3))
    }

    @Test
    fun `fails when security context has no authentication`() {
        SecurityContextHolder.clearContext()

        assertFailsWith<IllegalStateException> {
            api.answerLearningWord(WORD_ID, AnswerRequest(AnswerRequest.Action.KNOW))
        }

        verifyNoInteractions(learningService)
    }

    @Test
    fun `fails when authentication principal is not user id`() {
        authenticate("42")

        assertFailsWith<IllegalStateException> {
            api.answerLearningWord(WORD_ID, AnswerRequest(AnswerRequest.Action.KNOW))
        }

        verifyNoInteractions(learningService)
    }

    @Test
    fun `propagates service exception`() {
        val exception = LearningStageConflictException()
        doThrow(exception).whenever(learningService).answerLearningWord(WORD_ID, USER_ID, AnswerParams(LearningAction.KNOW, null))

        val thrown =
            assertFailsWith<LearningStageConflictException> {
                api.answerLearningWord(WORD_ID, AnswerRequest(AnswerRequest.Action.KNOW))
            }

        assertSame(exception, thrown)
    }

    @Test
    fun `returns mapped new card for authenticated user`() {
        val word = serviceWord()
        whenever(learningService.getCard(USER_ID))
            .thenReturn(ServiceCard.NewCard(word, TranslationDirection.EN_RU))

        val response = api.getLearningNextCard()

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            NewCard(
                direction = Card.Direction.EN_RU,
                word = apiWord(),
            ),
            response.body,
        )
        verify(learningService).getCard(USER_ID)
    }

    @Test
    fun `returns mapped rotation card for authenticated user`() {
        val word = serviceWord()
        whenever(learningService.getCard(USER_ID))
            .thenReturn(ServiceCard.RotationCard(word, TranslationDirection.RU_EN, stage = 3, penaltyStep = 1))

        val response = api.getLearningNextCard()

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            RotationCard(
                direction = Card.Direction.RU_EN,
                word = apiWord(),
                stage = 3,
                totalStages = 6,
                penaltyStep = 1,
            ),
            response.body,
        )
    }

    @Test
    fun `returns no content when there is no card to show`() {
        whenever(learningService.getCard(USER_ID)).thenReturn(null)

        val response = api.getLearningNextCard()

        assertEquals(HttpStatus.NO_CONTENT, response.statusCode)
        assertNull(response.body)
    }

    private fun serviceWord(): ServiceWord =
        ServiceWord(
            id = WORD_ID,
            word = "feel",
            transcription = "fiːl",
            translation = "чувствовать",
            type = WordType.VERB,
        )

    private fun apiWord(): Word =
        Word(
            id = WORD_ID,
            word = "feel",
            transcription = "fiːl",
            translation = "чувствовать",
            type = Word.Type.VERB,
        )

    private fun authenticate(principal: Any) {
        val authentication = UsernamePasswordAuthenticationToken(principal, null, emptyList())
        SecurityContextHolder.getContext().authentication = authentication
    }

    private companion object {
        const val USER_ID = 7
        const val WORD_ID = 67
    }
}
