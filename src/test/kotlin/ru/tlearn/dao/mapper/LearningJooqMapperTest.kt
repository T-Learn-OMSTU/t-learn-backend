package ru.tlearn.dao.mapper

import org.junit.jupiter.api.Test
import ru.tlearn.dao.model.LearningStatusEntity
import ru.tlearn.jooq.enums.LearningStatus
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LearningJooqMapperTest {
    @Test
    fun `maps statuses in both directions`() {
        assertEquals(LearningStatusEntity.IN_ROTATION, LearningJooqMapper.mapToStatusEntity(LearningStatus.IN_ROTATION))
        assertEquals(LearningStatusEntity.KNOWN, LearningJooqMapper.mapToStatusEntity(LearningStatus.KNOWN))
        assertEquals(LearningStatusEntity.LEARNED, LearningJooqMapper.mapToStatusEntity(LearningStatus.LEARNED))

        assertEquals(LearningStatus.IN_ROTATION, LearningJooqMapper.mapToStatus(LearningStatusEntity.IN_ROTATION))
        assertEquals(LearningStatus.KNOWN, LearningJooqMapper.mapToStatus(LearningStatusEntity.KNOWN))
        assertEquals(LearningStatus.LEARNED, LearningJooqMapper.mapToStatus(LearningStatusEntity.LEARNED))
    }

    @Test
    fun `maps instant to utc offset date time`() {
        val instant = Instant.parse("2026-01-15T12:00:00Z")

        val offsetDateTime = LearningJooqMapper.mapToOffsetDateTime(instant)

        assertEquals(ZoneOffset.UTC, offsetDateTime?.offset)
        assertEquals(instant, offsetDateTime?.toInstant())
        assertNull(LearningJooqMapper.mapToOffsetDateTime(null))
    }
}
