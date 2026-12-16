package ru.tlearn.dao.mapper

import ru.tlearn.dao.model.WordEntity
import ru.tlearn.jooq.tables.records.WordsRecord

object VocabularyJooqMapper {
    fun mapToEntity(record: WordsRecord): WordEntity =
        WordEntity(
            id = record.id!!,
            word = record.word!!,
            transcription = record.transcription!!,
            translation = record.translation!!,
            type = record.partOfSpeech!!.literal,
        )
}
