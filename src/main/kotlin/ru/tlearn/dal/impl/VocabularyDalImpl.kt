package ru.tlearn.dal.impl

import ru.tlearn.dal.VocabularyDal
import ru.tlearn.dal.mapper.VocabularyMapper.mapToWord
import ru.tlearn.dao.VocabularyDao
import ru.tlearn.service.model.Word

class VocabularyDalImpl(
    val vocabularyDao: VocabularyDao,
) : VocabularyDal {

    override fun findWord(wordId: Int): Word? =
        vocabularyDao.findWord(wordId)?.let { mapToWord(it) }
}