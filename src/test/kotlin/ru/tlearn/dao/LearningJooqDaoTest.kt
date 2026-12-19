package ru.tlearn.dao

import org.jooq.DSLContext
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import ru.tlearn.dao.model.LearningProgressEntity
import ru.tlearn.dao.model.LearningStatusEntity
import ru.tlearn.jooq.enums.WordPartOfSpeech
import ru.tlearn.jooq.tables.references.USERS
import ru.tlearn.jooq.tables.references.VOCABULARIES
import ru.tlearn.jooq.tables.references.WORDS
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class LearningJooqDaoTest {
    @Autowired
    private lateinit var dsl: DSLContext

    @Autowired
    private lateinit var learningDao: LearningDao

    @Test
    fun `insert stores progress and findForUpdate returns it`() {
        val userId = insertUser()
        val vocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId)
        val entity =
            LearningProgressEntity(
                userId = userId,
                wordId = wordId,
                vocabularyId = vocabularyId,
                status = LearningStatusEntity.IN_ROTATION,
                recoveryStep = 1,
                rotationStage = 3,
                nextReviewAt = NEXT_REVIEW_AT,
                lastReviewedAt = LAST_REVIEWED_AT,
            )

        val inserted = assertNotNull(learningDao.insert(entity))

        assertNotNull(inserted.id)
        assertEquals(userId, inserted.userId)
        assertEquals(wordId, inserted.wordId)
        assertEquals(vocabularyId, inserted.vocabularyId)
        assertEquals(LearningStatusEntity.IN_ROTATION, inserted.status)
        assertEquals(1, inserted.recoveryStep)
        assertEquals(3, inserted.rotationStage)
        assertEquals(NEXT_REVIEW_AT, inserted.nextReviewAt)
        assertEquals(LAST_REVIEWED_AT, inserted.lastReviewedAt)
        assertEquals(inserted, learningDao.findForUpdate(wordId, userId))
    }

    @Test
    fun `insert returns null on existing user word progress without changing row`() {
        val userId = insertUser()
        val vocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId)
        val existing =
            LearningProgressEntity(
                userId = userId,
                wordId = wordId,
                vocabularyId = vocabularyId,
                status = LearningStatusEntity.KNOWN,
                recoveryStep = null,
                rotationStage = null,
                nextReviewAt = null,
                lastReviewedAt = LAST_REVIEWED_AT,
            )
        val inserted = assertNotNull(learningDao.insert(existing))
        val conflicting =
            existing.copy(
                status = LearningStatusEntity.IN_ROTATION,
                recoveryStep = 0,
                rotationStage = 1,
                nextReviewAt = NEXT_REVIEW_AT,
            )

        assertNull(learningDao.insert(conflicting))

        assertEquals(inserted, learningDao.findForUpdate(wordId, userId))
    }

    @Test
    fun `update changes progress but preserves vocabulary`() {
        val userId = insertUser()
        val vocabularyId = insertVocabulary()
        val otherVocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId)
        val inserted =
            assertNotNull(
                learningDao.insert(
                    LearningProgressEntity(
                        userId = userId,
                        wordId = wordId,
                        vocabularyId = vocabularyId,
                        status = LearningStatusEntity.IN_ROTATION,
                        recoveryStep = 0,
                        rotationStage = 3,
                        nextReviewAt = NEXT_REVIEW_AT,
                        lastReviewedAt = LAST_REVIEWED_AT,
                    ),
                ),
            )
        val updatedAt = Instant.parse("2026-01-16T09:00:00Z")

        val updated =
            learningDao.update(
                inserted.copy(
                    vocabularyId = otherVocabularyId,
                    status = LearningStatusEntity.LEARNED,
                    recoveryStep = null,
                    rotationStage = 6,
                    nextReviewAt = null,
                    lastReviewedAt = updatedAt,
                ),
            )

        assertEquals(LearningStatusEntity.LEARNED, updated.status)
        assertEquals(6, updated.rotationStage)
        assertNull(updated.recoveryStep)
        assertNull(updated.nextReviewAt)
        assertEquals(updatedAt, updated.lastReviewedAt)
        assertEquals(vocabularyId, updated.vocabularyId)
        assertEquals(updated, learningDao.findForUpdate(wordId, userId))
    }

    @Test
    fun `findForUpdate returns null for missing progress`() {
        val userId = insertUser()
        val vocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId)

        assertNull(learningDao.findForUpdate(wordId, userId))
    }

    @Test
    fun `findProgressWordIds returns only words with progress of given user`() {
        val userId = insertUser()
        val otherUserId = insertUser()
        val vocabularyId = insertVocabulary()
        val wordWithProgress = insertWord(vocabularyId)
        val wordWithOtherUserProgress = insertWord(vocabularyId)
        val wordWithoutProgress = insertWord(vocabularyId)
        insertProgress(userId, wordWithProgress, vocabularyId)
        insertProgress(otherUserId, wordWithOtherUserProgress, vocabularyId)

        val result =
            learningDao.findProgressWordIds(
                userId,
                listOf(wordWithProgress, wordWithOtherUserProgress, wordWithoutProgress),
            )

        assertEquals(listOf(wordWithProgress), result)
    }

    @Test
    fun `findProgressWordIds returns empty list when no words have progress`() {
        val userId = insertUser()
        val vocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId)

        assertEquals(emptyList(), learningDao.findProgressWordIds(userId, listOf(wordId)))
    }

    @Test
    fun `findProgressWordIds returns empty list for empty word ids`() {
        assertEquals(emptyList(), learningDao.findProgressWordIds(1, emptyList()))
    }

    private fun insertProgress(
        userId: Int,
        wordId: Int,
        vocabularyId: Int,
    ) {
        learningDao.insert(
            LearningProgressEntity(
                userId = userId,
                wordId = wordId,
                vocabularyId = vocabularyId,
                status = LearningStatusEntity.IN_ROTATION,
                recoveryStep = 0,
                rotationStage = 1,
                nextReviewAt = NEXT_REVIEW_AT,
                lastReviewedAt = LAST_REVIEWED_AT,
            ),
        )
    }

    private fun insertUser(): Int =
        dsl
            .insertInto(USERS)
            .set(USERS.EMAIL, "user-${UUID.randomUUID()}@example.com")
            .returning(USERS.ID)
            .fetchOne(USERS.ID)!!

    private fun insertVocabulary(): Int =
        dsl
            .insertInto(VOCABULARIES)
            .set(VOCABULARIES.NAME, "vocabulary-${UUID.randomUUID()}")
            .returning(VOCABULARIES.ID)
            .fetchOne(VOCABULARIES.ID)!!

    private fun insertWord(vocabularyId: Int): Int =
        dsl
            .insertInto(WORDS)
            .set(WORDS.VOCABULARY_ID, vocabularyId)
            .set(WORDS.WORD, "word-${UUID.randomUUID()}")
            .set(WORDS.TRANSCRIPTION, "transcription")
            .set(WORDS.TRANSLATION, "translation")
            .set(WORDS.PART_OF_SPEECH, WordPartOfSpeech.NOUN)
            .returning(WORDS.ID)
            .fetchOne(WORDS.ID)!!

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer = PostgreSQLContainer("postgres:16-alpine")

        private val NEXT_REVIEW_AT: Instant = Instant.parse("2026-01-22T12:00:00Z")
        private val LAST_REVIEWED_AT: Instant = Instant.parse("2026-01-15T12:00:00Z")
    }
}
