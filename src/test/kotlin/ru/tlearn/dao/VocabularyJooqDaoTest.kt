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
import ru.tlearn.dao.model.WordEntity
import ru.tlearn.jooq.enums.WordPartOfSpeech
import ru.tlearn.jooq.tables.references.VOCABULARIES
import ru.tlearn.jooq.tables.references.WORDS
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@ActiveProfiles("test")
@SpringBootTest
@Testcontainers
@Transactional
class VocabularyJooqDaoTest {
    @Autowired
    private lateinit var dsl: DSLContext

    @Autowired
    private lateinit var vocabularyDao: VocabularyDao

    @Test
    fun `findWord returns mapped word`() {
        val vocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId, word = "feel", type = WordPartOfSpeech.VERB)

        val result = vocabularyDao.findWord(wordId)

        assertEquals(
            WordEntity(
                id = wordId,
                word = "feel",
                transcription = "transcription-feel",
                translation = "translation-feel",
                type = "VERB",
            ),
            result,
        )
    }

    @Test
    fun `findWord returns null for unknown word`() {
        assertNull(vocabularyDao.findWord(Int.MAX_VALUE))
    }

    @Test
    fun `getWords returns only words of requested vocabulary ordered by id`() {
        val vocabularyId = insertVocabulary()
        val otherVocabularyId = insertVocabulary()
        val first = insertWord(vocabularyId, word = "one")
        val second = insertWord(vocabularyId, word = "two")
        val foreign = insertWord(otherVocabularyId, word = "three")
        val third = insertWord(vocabularyId, word = "four")

        val result = vocabularyDao.getWords(vocabularyId, null, 10)

        assertEquals(listOf(first, second, third), result.map { it.id })
        assertTrue(result.none { it.id == foreign })
    }

    @Test
    fun `getWords applies cursor and limit`() {
        val vocabularyId = insertVocabulary()
        val first = insertWord(vocabularyId, word = "one")
        val second = insertWord(vocabularyId, word = "two")
        val third = insertWord(vocabularyId, word = "three")
        val fourth = insertWord(vocabularyId, word = "four")

        val result = vocabularyDao.getWords(vocabularyId, first, 2)

        assertEquals(listOf(second, third), result.map { it.id })
        assertTrue(vocabularyDao.getWords(vocabularyId, fourth, 10).isEmpty())
    }

    @Test
    fun `getWords returns empty list for vocabulary without words`() {
        val vocabularyId = insertVocabulary()

        assertTrue(vocabularyDao.getWords(vocabularyId, null, 10).isEmpty())
    }

    @Test
    fun `getWords returns empty list for unknown vocabulary`() {
        assertTrue(vocabularyDao.getWords(Int.MAX_VALUE, null, 10).isEmpty())
    }

    @Test
    fun `isWordBelongsToVocabulary checks word and vocabulary pair`() {
        val vocabularyId = insertVocabulary()
        val otherVocabularyId = insertVocabulary()
        val wordId = insertWord(vocabularyId, word = "word")

        assertTrue(vocabularyDao.isWordBelongsToVocabulary(wordId, vocabularyId))
        assertFalse(vocabularyDao.isWordBelongsToVocabulary(wordId, otherVocabularyId))
        assertFalse(vocabularyDao.isWordBelongsToVocabulary(Int.MAX_VALUE, vocabularyId))
    }

    private fun insertVocabulary(): Int =
        dsl
            .insertInto(VOCABULARIES)
            .set(VOCABULARIES.NAME, "vocabulary-${UUID.randomUUID()}")
            .returning(VOCABULARIES.ID)
            .fetchOne(VOCABULARIES.ID)!!

    private fun insertWord(
        vocabularyId: Int,
        word: String,
        type: WordPartOfSpeech = WordPartOfSpeech.NOUN,
    ): Int =
        dsl
            .insertInto(WORDS)
            .set(WORDS.VOCABULARY_ID, vocabularyId)
            .set(WORDS.WORD, word)
            .set(WORDS.TRANSCRIPTION, "transcription-$word")
            .set(WORDS.TRANSLATION, "translation-$word")
            .set(WORDS.PART_OF_SPEECH, type)
            .returning(WORDS.ID)
            .fetchOne(WORDS.ID)!!

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer = PostgreSQLContainer("postgres:16-alpine")
    }
}
