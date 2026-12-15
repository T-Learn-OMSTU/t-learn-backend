package ru.tlearn.service.impl

import ru.tlearn.dal.VocabularyDal
import ru.tlearn.service.VocabularyLearningService
import ru.tlearn.service.model.Word
import ru.tlearn.service.model.WordNotFoundException

class VocabularyServiceImpl(
    private val vocabularyDal: VocabularyDal
) : VocabularyLearningService {

    override fun getWord(wordId: Int): Word =
        vocabularyDal.findWord(wordId) ?: throw WordNotFoundException(wordId)

    override fun getWords(vocabularyId: Int, afterWordId: Int?, limit: Int): List<Word> {
        vocabularyDal.get
    }

    override fun isWordBelongsToVocabulary(wordId: Int, vocabularyId: Int): Boolean {
        TODO("Not yet implemented")
    }
}