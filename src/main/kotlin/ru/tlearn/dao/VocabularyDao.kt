package ru.tlearn.dao

import ru.tlearn.dao.model.WordEntity

interface VocabularyDao {
    fun findWord(wordId: Int): WordEntity?

    fun getWords(
        vocabularyId: Int,
        afterWordId: Int?,
        limit: Int,
    ): List<WordEntity>

    fun isWordBelongsToVocabulary(
        wordId: Int,
        vocabularyId: Int,
    ): Boolean
}
