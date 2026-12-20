package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStageConflictException
import ru.tlearn.service.model.LearningStatus
import java.time.Duration
import java.time.Instant
import java.util.stream.Stream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LearningStateMachineTest {
    @Test
    fun `new word KNOW marks word known and records review time`() {
        val result =
            LearningStateMachine.transition(
                current = null,
                action = LearningAction.KNOW,
                expectedStage = null,
                now = NOW,
            )

        assertEquals(
            LearningProgress(
                status = LearningStatus.KNOWN,
                recoveryStep = null,
                rotationStage = null,
                nextReviewAt = null,
                lastReviewedAt = NOW,
            ),
            result,
        )
    }

    @Test
    fun `new word UNKNOWN starts rotation at stage 1 with five minute delay`() {
        val result =
            LearningStateMachine.transition(
                current = null,
                action = LearningAction.UNKNOWN,
                expectedStage = null,
                now = NOW,
            )

        assertEquals(
            expectedInRotation(stage = 1, recoveryStep = 0, nextReviewAt = NOW.plus(Duration.ofMinutes(5))),
            result,
        )
    }

    @ParameterizedTest
    @EnumSource(value = LearningAction::class, names = ["REMEMBERED", "FORGOT"])
    fun `new word rejects REMEMBERED and FORGOT`(action: LearningAction) {
        assertFailsWith<LearningActionNotAllowedException> {
            LearningStateMachine.transition(
                current = null,
                action = action,
                expectedStage = null,
                now = NOW,
            )
        }
    }

    @Test
    fun `new word with expected stage throws stage conflict`() {
        assertFailsWith<LearningStageConflictException> {
            LearningStateMachine.transition(
                current = null,
                action = LearningAction.UNKNOWN,
                expectedStage = 1,
                now = NOW,
            )
        }
    }

    @ParameterizedTest
    @MethodSource("advanceCases")
    fun `REMEMBERED at regular recovery advances stage and schedules next review`(
        stage: Int,
        expectedStage: Int,
        expectedNextReviewAt: Instant,
    ) {
        val current = inRotation(stage = stage, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(
            expectedInRotation(
                stage = expectedStage,
                recoveryStep = 0,
                nextReviewAt = expectedNextReviewAt,
            ),
            result,
        )
    }

    @Test
    fun `REMEMBERED at stage 6 with recovery step 0 marks word learned`() {
        val current = inRotation(stage = 6, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(learnedProgress(), result)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 3, 4, 5, 6])
    fun `FORGOT at regular recovery keeps stage and starts first penalty review`(stage: Int) {
        val current = inRotation(stage = stage, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.FORGOT)

        assertEquals(
            expectedInRotation(
                stage = stage,
                recoveryStep = 1,
                nextReviewAt = NOW.plus(Duration.ofMinutes(5)),
            ),
            result,
        )
    }

    @Test
    fun `FORGOT at final stage 6 starts penalty review instead of marking word learned`() {
        val current = inRotation(stage = 6, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.FORGOT)

        assertEquals(
            expectedInRotation(
                stage = 6,
                recoveryStep = 1,
                nextReviewAt = NOW.plus(Duration.ofMinutes(5)),
            ),
            result,
        )
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 3, 4, 5, 6])
    fun `REMEMBERED at first recovery step keeps stage and schedules second penalty review`(stage: Int) {
        val current = inRotation(stage = stage, recoveryStep = 1, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(
            expectedInRotation(
                stage = stage,
                recoveryStep = 2,
                nextReviewAt = NOW.plus(Duration.ofHours(1)),
            ),
            result,
        )
    }

    @ParameterizedTest
    @MethodSource("advanceCases")
    fun `REMEMBERED at second recovery step advances stage and resets recovery`(
        stage: Int,
        expectedStage: Int,
        expectedNextReviewAt: Instant,
    ) {
        val current = inRotation(stage = stage, recoveryStep = 2, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(
            expectedInRotation(
                stage = expectedStage,
                recoveryStep = 0,
                nextReviewAt = expectedNextReviewAt,
            ),
            result,
        )
    }

    @Test
    fun `REMEMBERED at stage 6 with recovery step 2 marks word learned`() {
        val current = inRotation(stage = 6, recoveryStep = 2, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(learnedProgress(), result)
    }

    @Test
    fun `FORGOT at first recovery step keeps stage and recovery step`() {
        val current = inRotation(stage = 3, recoveryStep = 1, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.FORGOT)

        assertEquals(
            expectedInRotation(
                stage = 3,
                recoveryStep = 1,
                nextReviewAt = NOW.plus(Duration.ofMinutes(5)),
            ),
            result,
        )
    }

    @Test
    fun `FORGOT at second recovery step keeps stage and resets recovery step to first`() {
        val current = inRotation(stage = 3, recoveryStep = 2, nextReviewAt = MATURE_DUE_AT)

        val result = transition(current, LearningAction.FORGOT)

        assertEquals(
            expectedInRotation(
                stage = 3,
                recoveryStep = 1,
                nextReviewAt = NOW.plus(Duration.ofMinutes(5)),
            ),
            result,
        )
    }

    @ParameterizedTest
    @EnumSource(value = LearningAction::class, names = ["KNOW", "UNKNOWN"])
    fun `IN_ROTATION rejects KNOW and UNKNOWN`(action: LearningAction) {
        val current = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        assertFailsWith<LearningActionNotAllowedException> {
            transition(current, action)
        }
    }

    @ParameterizedTest
    @MethodSource("knownAndLearnedWithAllActions")
    fun `KNOWN and LEARNED reject all actions`(
        current: LearningProgress,
        action: LearningAction,
        expectedStage: Int?,
    ) {
        assertFailsWith<LearningActionNotAllowedException> {
            LearningStateMachine.transition(
                current = current,
                action = action,
                expectedStage = expectedStage,
                now = NOW,
            )
        }
    }

    @ParameterizedTest
    @EnumSource(value = LearningAction::class, names = ["REMEMBERED", "FORGOT"])
    fun `future next review rejects REMEMBERED and FORGOT`(action: LearningAction) {
        val current = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(1))

        assertFailsWith<LearningActionNotAllowedException> {
            transition(current, action)
        }
    }

    @Test
    fun `next review equal to now is mature`() {
        val current = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW)

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(
            expectedInRotation(
                stage = 4,
                recoveryStep = 0,
                nextReviewAt = expectedNextReviewAtForStage(4),
            ),
            result,
        )
    }

    @Test
    fun `overdue next review uses passed now as base for new schedule`() {
        val current =
            inRotation(
                stage = 3,
                recoveryStep = 0,
                nextReviewAt = NOW.minus(Duration.ofDays(30)),
            )

        val result = transition(current, LearningAction.REMEMBERED)

        assertEquals(
            expectedInRotation(
                stage = 4,
                recoveryStep = 0,
                nextReviewAt = expectedNextReviewAtForStage(4),
            ),
            result,
        )
    }

    @ParameterizedTest
    @MethodSource("corruptedInRotationStates")
    fun `corrupted IN_ROTATION state throws illegal state`(current: LearningProgress) {
        assertFailsWith<IllegalStateException> {
            LearningStateMachine.transition(
                current = current,
                action = LearningAction.REMEMBERED,
                expectedStage = current.rotationStage,
                now = NOW,
            )
        }
    }

    @Test
    fun `mismatched expected stage in IN_ROTATION throws stage conflict`() {
        val current = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = MATURE_DUE_AT)

        assertFailsWith<LearningStageConflictException> {
            LearningStateMachine.transition(
                current = current,
                action = LearningAction.REMEMBERED,
                expectedStage = 4,
                now = NOW,
            )
        }
    }

    private fun transition(
        current: LearningProgress,
        action: LearningAction,
    ): LearningProgress =
        LearningStateMachine.transition(
            current = current,
            action = action,
            expectedStage = current.rotationStage,
            now = NOW,
        )

    private companion object {
        val NOW: Instant = Instant.parse("2026-01-15T12:00:00Z")
        val OLD_REVIEWED_AT: Instant = Instant.parse("2025-12-15T12:00:00Z")
        val MATURE_DUE_AT: Instant = Instant.parse("2026-01-15T11:59:00Z")

        fun inRotation(
            stage: Int?,
            recoveryStep: Int?,
            nextReviewAt: Instant?,
            lastReviewedAt: Instant? = OLD_REVIEWED_AT,
        ): LearningProgress =
            LearningProgress(
                status = LearningStatus.IN_ROTATION,
                recoveryStep = recoveryStep,
                rotationStage = stage,
                nextReviewAt = nextReviewAt,
                lastReviewedAt = lastReviewedAt,
            )

        fun expectedInRotation(
            stage: Int,
            recoveryStep: Int,
            nextReviewAt: Instant,
        ): LearningProgress =
            inRotation(
                stage = stage,
                recoveryStep = recoveryStep,
                nextReviewAt = nextReviewAt,
                lastReviewedAt = NOW,
            )

        fun learnedProgress(): LearningProgress =
            LearningProgress(
                status = LearningStatus.LEARNED,
                recoveryStep = null,
                rotationStage = 6,
                nextReviewAt = null,
                lastReviewedAt = NOW,
            )

        fun expectedNextReviewAtForStage(stage: Int): Instant =
            when (stage) {
                1 -> NOW.plus(Duration.ofMinutes(5))
                2 -> Instant.parse("2026-01-15T13:00:00Z")
                3 -> Instant.parse("2026-01-16T12:00:00Z")
                4 -> Instant.parse("2026-01-22T12:00:00Z")
                5 -> Instant.parse("2026-02-15T12:00:00Z")
                6 -> Instant.parse("2026-04-15T12:00:00Z")
                else -> error("Unexpected stage: $stage")
            }

        @JvmStatic
        fun advanceCases(): Stream<Arguments> {
            val cases =
                (1..5).map { stage ->
                    Arguments.of(stage, stage + 1, expectedNextReviewAtForStage(stage + 1))
                }
            return cases.stream()
        }

        @JvmStatic
        fun knownAndLearnedWithAllActions(): Stream<Arguments> {
            val known =
                LearningProgress(
                    status = LearningStatus.KNOWN,
                    recoveryStep = null,
                    rotationStage = null,
                    nextReviewAt = null,
                    lastReviewedAt = OLD_REVIEWED_AT,
                )
            val learned =
                LearningProgress(
                    status = LearningStatus.LEARNED,
                    recoveryStep = null,
                    rotationStage = 6,
                    nextReviewAt = null,
                    lastReviewedAt = OLD_REVIEWED_AT,
                )

            val cases =
                listOf(known to null, learned to 6)
                    .flatMap { (progress, expectedStage) ->
                        LearningAction.entries.map { action ->
                            Arguments.of(progress, action, expectedStage)
                        }
                    }
            return cases.stream()
        }

        @JvmStatic
        fun corruptedInRotationStates(): Stream<Arguments> =
            listOf(
                Arguments.of(inRotation(stage = null, recoveryStep = 0, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 0, recoveryStep = 0, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 7, recoveryStep = 0, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 3, recoveryStep = null, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 3, recoveryStep = -1, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 3, recoveryStep = 3, nextReviewAt = NOW)),
                Arguments.of(inRotation(stage = 3, recoveryStep = 0, nextReviewAt = null)),
            ).stream()
    }
}
