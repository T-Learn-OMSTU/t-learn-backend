package ru.tlearn.api.mapper

import org.junit.jupiter.api.Test
import ru.tlearn.api.model.AnswerRequest
import ru.tlearn.api.model.AnswerResponse
import ru.tlearn.service.model.AnswerParams
import ru.tlearn.service.model.AnswerResult
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningStatus
import java.time.Instant
import kotlin.test.assertEquals

class LearningMapperTest {
    @Test
    fun `maps all request actions to service actions`() {
        assertEquals(LearningAction.KNOW, LearningMapper.mapToAction(AnswerRequest.Action.KNOW))
        assertEquals(LearningAction.UNKNOWN, LearningMapper.mapToAction(AnswerRequest.Action.UNKNOWN))
        assertEquals(LearningAction.REMEMBERED, LearningMapper.mapToAction(AnswerRequest.Action.REMEMBERED))
        assertEquals(LearningAction.FORGOT, LearningMapper.mapToAction(AnswerRequest.Action.FORGOT))
    }

    @Test
    fun `maps answer request preserving expected stage`() {
        assertEquals(
            AnswerParams(action = LearningAction.REMEMBERED, expectedStage = 3),
            LearningMapper.mapAnswerRequestToService(
                AnswerRequest(action = AnswerRequest.Action.REMEMBERED, expectedStage = 3),
            ),
        )
        assertEquals(
            AnswerParams(action = LearningAction.UNKNOWN, expectedStage = null),
            LearningMapper.mapAnswerRequestToService(
                AnswerRequest(action = AnswerRequest.Action.UNKNOWN),
            ),
        )
    }

    @Test
    fun `maps in rotation answer result to response`() {
        val dueAt = Instant.parse("2026-01-15T13:00:00Z")

        val response =
            LearningMapper.mapAnswerServiceToResponse(
                AnswerResult(
                    wordId = WORD_ID,
                    status = LearningStatus.IN_ROTATION,
                    stage = 4,
                    dueAt = dueAt,
                ),
            )

        assertEquals(
            AnswerResponse(
                wordId = WORD_ID,
                status = AnswerResponse.Status.IN_ROTATION,
                stage = 4,
                dueAt = dueAt,
            ),
            response,
        )
    }

    @Test
    fun `maps known and learned answer results with null due at`() {
        assertEquals(
            AnswerResponse(
                wordId = WORD_ID,
                status = AnswerResponse.Status.KNOWN,
                stage = null,
                dueAt = null,
            ),
            LearningMapper.mapAnswerServiceToResponse(
                AnswerResult(
                    wordId = WORD_ID,
                    status = LearningStatus.KNOWN,
                    stage = null,
                    dueAt = null,
                ),
            ),
        )
        assertEquals(
            AnswerResponse(
                wordId = WORD_ID,
                status = AnswerResponse.Status.LEARNED,
                stage = 6,
                dueAt = null,
            ),
            LearningMapper.mapAnswerServiceToResponse(
                AnswerResult(
                    wordId = WORD_ID,
                    status = LearningStatus.LEARNED,
                    stage = 6,
                    dueAt = null,
                ),
            ),
        )
    }

    private companion object {
        const val WORD_ID = 67
    }
}
