package ru.tlearn.service

import ru.tlearn.service.model.LearningAction
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStage
import ru.tlearn.service.model.LearningStageConflictException
import ru.tlearn.service.model.LearningStatus
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

object LearningStateMachine {
    private val penaltyFirst: Duration = Duration.ofMinutes(5)
    private val penaltySecond: Duration = Duration.ofHours(1)

    fun transition(
        current: LearningProgress?,
        action: LearningAction,
        expectedStage: Int?,
        now: Instant,
    ): LearningProgress {
        if (current == null) {
            if (expectedStage != null) {
                throw LearningStageConflictException()
            }

            return when (action) {
                LearningAction.KNOW -> known(now)
                LearningAction.UNKNOWN ->
                    inRotation(
                        stage = 1,
                        recoveryStep = 0,
                        nextReviewAt = nextReviewAt(1, now),
                        now = now,
                    )
                LearningAction.FORGOT, LearningAction.REMEMBERED ->
                    throw LearningActionNotAllowedException()
            }
        }

        if (current.status != LearningStatus.IN_ROTATION) {
            throw LearningActionNotAllowedException()
        }

        if (
            current.rotationStage == null ||
            current.rotationStage !in LearningStage.MIN..LearningStage.MAX ||
            current.recoveryStep == null ||
            current.recoveryStep !in 0..2 ||
            current.nextReviewAt == null
        ) {
            error("invalid IN_ROTATION progress state")
        }

        if (expectedStage != current.rotationStage) {
            throw LearningStageConflictException()
        }

        if (current.nextReviewAt.isAfter(now)) {
            throw LearningActionNotAllowedException()
        }

        return when (action) {
            LearningAction.REMEMBERED ->
                remembered(current.rotationStage, current.recoveryStep, now)
            LearningAction.FORGOT ->
                forgot(current.rotationStage, now)
            LearningAction.KNOW, LearningAction.UNKNOWN ->
                throw LearningActionNotAllowedException()
        }
    }

    private fun known(now: Instant): LearningProgress =
        LearningProgress(
            status = LearningStatus.KNOWN,
            recoveryStep = null,
            rotationStage = null,
            nextReviewAt = null,
            lastReviewedAt = now,
        )

    private fun inRotation(
        stage: Int,
        recoveryStep: Int,
        nextReviewAt: Instant,
        now: Instant,
    ): LearningProgress =
        LearningProgress(
            status = LearningStatus.IN_ROTATION,
            recoveryStep = recoveryStep,
            rotationStage = stage,
            nextReviewAt = nextReviewAt,
            lastReviewedAt = now,
        )

    private fun nextReviewAt(
        stage: Int,
        now: Instant,
    ): Instant =
        when (stage) {
            1 -> now.plus(Duration.ofMinutes(5))
            2 -> now.plus(Duration.ofHours(1))
            3 -> now.plus(Duration.ofDays(1))
            4 -> now.plus(Duration.ofDays(7))
            5 -> now.plusMonthsInUtc(1)
            6 -> now.plusMonthsInUtc(3)
            else -> error("Invalid rotation stage")
        }

    private fun remembered(
        stage: Int,
        recoveryStep: Int,
        now: Instant,
    ): LearningProgress =
        when (recoveryStep) {
            0 -> advance(stage, now)

            1 -> inRotation(stage, 2, now.plus(penaltySecond), now)

            2 -> advance(stage, now)

            else -> error("Invalid recovery step")
        }

    private fun forgot(
        stage: Int,
        now: Instant,
    ): LearningProgress = inRotation(stage, 1, now.plus(penaltyFirst), now)

    private fun advance(
        stage: Int,
        now: Instant,
    ): LearningProgress {
        if (stage == LearningStage.MAX) {
            return LearningProgress(
                status = LearningStatus.LEARNED,
                rotationStage = LearningStage.MAX,
                recoveryStep = null,
                nextReviewAt = null,
                lastReviewedAt = now,
            )
        }

        val nextStage = stage + 1

        return inRotation(
            stage = nextStage,
            recoveryStep = 0,
            nextReviewAt = nextReviewAt(nextStage, now),
            now = now,
        )
    }

    private fun Instant.plusMonthsInUtc(months: Long): Instant =
        atZone(ZoneOffset.UTC)
            .plusMonths(months)
            .toInstant()
}
