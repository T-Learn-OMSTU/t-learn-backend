package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import ru.tlearn.dal.VocabularyDal
import ru.tlearn.service.impl.VocabularyServiceImpl
import ru.tlearn.service.model.Word
import ru.tlearn.service.model.WordNotFoundException
import ru.tlearn.service.model.WordType
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class VocabularyServiceTest {
    private val vocabularyDal = mock<VocabularyDal>()
    private val vocabularyService = VocabularyServiceImpl(vocabularyDal)

    @Test
    fun `getWord returns word from dal`() {
        whenever(vocabularyDal.findWord(WORD_ID)).thenReturn(WORD)

        val result = vocabularyService.getWord(WORD_ID)

        assertSame(WORD, result)
        verify(vocabularyDal).findWord(WORD_ID)
    }

    @Test
    fun `getWord throws word not found when dal returns null`() {
        whenever(vocabularyDal.findWord(WORD_ID)).thenReturn(null)

        assertFailsWith<WordNotFoundException> {
            vocabularyService.getWord(WORD_ID)
        }
    }

    @Test
    fun `getWords delegates cursor and limit to dal`() {
        val words = listOf(WORD)
        whenever(vocabularyDal.getWords(VOCABULARY_ID, AFTER_WORD_ID, LIMIT)).thenReturn(words)

        val result = vocabularyService.getWords(VOCABULARY_ID, AFTER_WORD_ID, LIMIT)

        assertEquals(words, result)
        verify(vocabularyDal).getWords(VOCABULARY_ID, AFTER_WORD_ID, LIMIT)
    }

    @Test
    fun `getWords passes null cursor for first page`() {
        whenever(vocabularyDal.getWords(VOCABULARY_ID, null, LIMIT)).thenReturn(emptyList())

        val result = vocabularyService.getWords(VOCABULARY_ID, null, LIMIT)

        assertEquals(emptyList(), result)
        verify(vocabularyDal).getWords(VOCABULARY_ID, null, LIMIT)
    }

    @Test
    fun `getWords accepts minimum and maximum limits`() {
        whenever(vocabularyDal.getWords(VOCABULARY_ID, null, 1)).thenReturn(emptyList())
        whenever(vocabularyDal.getWords(VOCABULARY_ID, null, 100)).thenReturn(emptyList())

        vocabularyService.getWords(VOCABULARY_ID, null, 1)
        vocabularyService.getWords(VOCABULARY_ID, null, 100)

        verify(vocabularyDal).getWords(VOCABULARY_ID, null, 1)
        verify(vocabularyDal).getWords(VOCABULARY_ID, null, 100)
    }

    @Test
    fun `getWords rejects limit outside bounds`() {
        listOf(0, -1, 101).forEach { limit ->
            assertFailsWith<IllegalArgumentException> {
                vocabularyService.getWords(VOCABULARY_ID, null, limit)
            }
        }

        verifyNoInteractions(vocabularyDal)
    }

    @Test
    fun `isWordBelongsToVocabulary returns true from dal`() {
        whenever(vocabularyDal.isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)).thenReturn(true)

        assertTrue(vocabularyService.isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID))
        verify(vocabularyDal).isWordBelongsToVocabulary(WORD_ID, VOCABULARY_ID)
    }

    @Test
    fun `isWordBelongsToVocabulary returns false from dal`() {
        whenever(vocabularyDal.isWordBelongsToVocabulary(WORD_ID, OTHER_VOCABULARY_ID)).thenReturn(false)

        assertFalse(vocabularyService.isWordBelongsToVocabulary(WORD_ID, OTHER_VOCABULARY_ID))
        verify(vocabularyDal).isWordBelongsToVocabulary(WORD_ID, OTHER_VOCABULARY_ID)
    }

    private companion object {
        const val WORD_ID = 67
        const val VOCABULARY_ID = 3
        const val OTHER_VOCABULARY_ID = 4
        const val AFTER_WORD_ID = 66
        const val LIMIT = 20

        val WORD =
            Word(
                id = WORD_ID,
                word = "feel",
                transcription = "fiːl",
                translation = "чувствовать",
                type = WordType.VERB,
            )
    }
}
