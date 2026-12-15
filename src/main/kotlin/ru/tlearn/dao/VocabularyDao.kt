package ru.tlearn.dao

import ru.tlearn.dao.model.WordEntity

interface VocabularyDao {

    fun findWord(wordId: Int): WordEntity?
}