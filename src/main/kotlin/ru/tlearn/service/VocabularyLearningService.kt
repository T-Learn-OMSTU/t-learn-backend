package ru.tlearn.service

import ru.tlearn.service.model.Word

interface VocabularyLearningService {
    fun getWord(wordId: Int): Word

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
