package ru.tlearn.dal

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.SimpleTransactionStatus
import org.springframework.transaction.support.TransactionTemplate
import ru.tlearn.dal.impl.LearningDalImpl
import ru.tlearn.dal.mapper.LearningMapper
import ru.tlearn.dao.LearningDao
import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.service.model.LearningActionNotAllowedException
import ru.tlearn.service.model.LearningProgress
import ru.tlearn.service.model.LearningStatus
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class LearningDalImplTest {
    private val learningDao = mock<LearningDao>()
    private val transactionManager = mock<PlatformTransactionManager>()
    private val learningDal = LearningDalImpl(learningDao, TransactionTemplate(transactionManager))

    @BeforeEach
    fun setUp() {
        whenever(transactionManager.getTransaction(any<TransactionDefinition>())).thenReturn(SimpleTransactionStatus())
    }

    @Test
    fun `applyAnswer inserts new progress when row does not exist`() {
        val updated = inRotation(stage = 1, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(300))
        val received = mutableListOf<LearningProgress?>()
        whenever(learningDao.findForUpdate(WORD_ID, USER_ID)).thenReturn(null)
        whenever(learningDao.insert(any())).thenReturn(entityFrom(updated).copy(id = 10))

        val result =
            learningDal.applyAnswer(USER_ID, WORD_ID, VOCABULARY_ID) { current ->
                received += current
                updated
            }

        assertEquals(listOf<LearningProgress?>(null), received)
        assertEquals(updated, result)
        verify(learningDao).insert(entityFrom(updated))
        verify(learningDao, never()).update(any())
        verify(transactionManager).commit(any())
    }

    @Test
    fun `applyAnswer updates existing progress with transitioned state`() {
        val current = inRotation(stage = 3, recoveryStep = 0, nextReviewAt = NOW.minusSeconds(60))
        val updated = inRotation(stage = 4, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(604800))
        val received = mutableListOf<LearningProgress?>()
        whenever(learningDao.findForUpdate(WORD_ID, USER_ID)).thenReturn(entityFrom(current).copy(id = 10))
        whenever(learningDao.update(any())).thenReturn(entityFrom(updated).copy(id = 10))

        val result =
            learningDal.applyAnswer(USER_ID, WORD_ID, VOCABULARY_ID) { progress ->
                received += progress
                updated
            }

        assertEquals(listOf<LearningProgress?>(current), received)
        assertEquals(updated, result)
        verify(learningDao).update(entityFrom(updated))
        verify(learningDao, never()).insert(any())
    }

    @Test
    fun `applyAnswer reapplies transition when insert hits conflict`() {
        val firstAttempt = inRotation(stage = 1, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(300))
        val existing = inRotation(stage = 1, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(300))
        val secondAttempt = inRotation(stage = 2, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(3600))
        val received = mutableListOf<LearningProgress?>()
        whenever(learningDao.findForUpdate(WORD_ID, USER_ID))
            .thenReturn(null, entityFrom(existing).copy(id = 10))
        whenever(learningDao.insert(any())).thenReturn(null)
        whenever(learningDao.update(any())).thenReturn(entityFrom(secondAttempt).copy(id = 10))

        val result =
            learningDal.applyAnswer(USER_ID, WORD_ID, VOCABULARY_ID) { progress ->
                received += progress
                if (progress == null) firstAttempt else secondAttempt
            }

        assertEquals(listOf(null, existing), received)
        assertEquals(secondAttempt, result)
        verify(learningDao).insert(entityFrom(firstAttempt))
        verify(learningDao).update(entityFrom(secondAttempt))
    }

    @Test
    fun `applyAnswer fails when row is missing after insert conflict`() {
        whenever(learningDao.findForUpdate(WORD_ID, USER_ID)).thenReturn(null)
        whenever(learningDao.insert(any())).thenReturn(null)

        assertFailsWith<IllegalStateException> {
            learningDal.applyAnswer(USER_ID, WORD_ID, VOCABULARY_ID) { progress ->
                inRotation(stage = 1, recoveryStep = 0, nextReviewAt = NOW.plusSeconds(300))
            }
        }

        verify(learningDao, never()).update(any())
    }

    @Test
    fun `applyAnswer propagates transition exception and rolls back`() {
        val exception = LearningActionNotAllowedException()
        whenever(learningDao.findForUpdate(WORD_ID, USER_ID)).thenReturn(null)

        val thrown =
            assertFailsWith<LearningActionNotAllowedException> {
                learningDal.applyAnswer(USER_ID, WORD_ID, VOCABULARY_ID) { throw exception }
            }

        assertSame(exception, thrown)
        verify(learningDao, never()).insert(any())
        verify(learningDao, never()).update(any())
        verify(transactionManager).rollback(any())
        verify(transactionManager, never()).commit(any())
    }

    @Test
    fun `findProgressWordIds delegates to dao`() {
        val wordIds = listOf(WORD_ID, 68, 69)
        whenever(learningDao.findProgressWordIds(USER_ID, wordIds)).thenReturn(listOf(68))

        val result = learningDal.findProgressWordIds(USER_ID, wordIds)

        assertEquals(listOf(68), result)
        verify(learningDao).findProgressWordIds(USER_ID, wordIds)
    }

    private fun entityFrom(progress: LearningProgress): LearningProgressEntity =
        LearningMapper.mapToLearningEntity(WORD_ID, USER_ID, VOCABULARY_ID, progress)

    private fun inRotation(
        stage: Int,
        recoveryStep: Int,
        nextReviewAt: Instant,
    ): LearningProgress =
        LearningProgress(
            status = LearningStatus.IN_ROTATION,
            recoveryStep = recoveryStep,
            rotationStage = stage,
            nextReviewAt = nextReviewAt,
            lastReviewedAt = LAST_REVIEWED_AT,
        )

    private companion object {
        const val USER_ID = 7
        const val WORD_ID = 67
        const val VOCABULARY_ID = 3

        val NOW: Instant = Instant.parse("2026-01-15T12:00:00Z")
        val LAST_REVIEWED_AT: Instant = Instant.parse("2026-01-15T11:00:00Z")
    }
}
