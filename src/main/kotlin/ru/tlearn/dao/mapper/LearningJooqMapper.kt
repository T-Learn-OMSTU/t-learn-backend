package ru.tlearn.dao.mapper

import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.dao.model.LearningStatusEntity
import ru.tlearn.jooq.enums.LearningStatus
import ru.tlearn.jooq.tables.records.UserWordProgressRecord
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

object LearningJooqMapper {
    fun mapToStatusEntity(record: LearningStatus): LearningStatusEntity =
        when (record) {
            LearningStatus.KNOWN -> LearningStatusEntity.KNOWN
            LearningStatus.LEARNED -> LearningStatusEntity.LEARNED
            LearningStatus.IN_ROTATION -> LearningStatusEntity.IN_ROTATION
        }

    fun mapToStatus(status: LearningStatusEntity): LearningStatus =
        when (status) {
            LearningStatusEntity.KNOWN -> LearningStatus.KNOWN
            LearningStatusEntity.LEARNED -> LearningStatus.LEARNED
            LearningStatusEntity.IN_ROTATION -> LearningStatus.IN_ROTATION
        }

    fun mapToLearningEntity(record: UserWordProgressRecord): LearningProgressEntity =
        LearningProgressEntity(
            id = record.id,
            userId = record.userId!!,
            wordId = record.wordId!!,
            vocabularyId = record.vocabularyId!!,
            status = mapToStatusEntity(record.status!!),
            recoveryStep = record.recoveryStep,
            rotationStage = record.rotationStage,
            nextReviewAt = record.nextReviewAt.toInstantOrNull(),
            lastReviewedAt = record.lastReviewedAt.toInstantOrNull(),
        )

    fun mapToOffsetDateTime(instant: Instant?): OffsetDateTime? = instant?.atOffset(ZoneOffset.UTC)

    private fun OffsetDateTime?.toInstantOrNull(): Instant? = this?.toInstant()
}
