package ru.tlearn.dal.mapper

import ru.tlearn.dao.model.WordEntity
import ru.tlearn.service.model.Word
import ru.tlearn.service.model.WordType

object VocabularyMapper {

    fun mapToType(type: String): WordType =
        WordType.valueOf(type)

    fun mapToWord(entity: WordEntity): Word =
        Word(
            id = entity.id,
            word = entity.word,
            transcription = entity.transcription,
            translation = entity.translation,
            type = mapToType(entity.type),
        )
}