package ru.tlearn.dal

import ru.tlearn.service.model.Word

interface VocabularyDal {
    fun findWord(wordId: Int): Word?

    fun getWords(
        vocabularyId: Int,
        afterWordId: Int?,
        limit: Int,
    ): List<Word>

    fun isWordBelongsToVocabulary(
        wordId: Int,
        vocabularyId: Int,
    ): Boolean
}
