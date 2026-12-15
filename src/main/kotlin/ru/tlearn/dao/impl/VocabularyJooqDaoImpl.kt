package ru.tlearn.dao.impl

import org.jooq.DSLContext
import ru.tlearn.dao.VocabularyDao
import ru.tlearn.dao.mapper.VocabularyJooqMapper
import ru.tlearn.dao.model.WordEntity
import ru.tlearn.jooq.tables.references.WORDS

class VocabularyJooqDaoImpl(
    private val dsl: DSLContext,
) : VocabularyDao {

    override fun findWord(wordId: Int): WordEntity? =
        dsl
            .selectFrom(WORDS)
            .where(WORDS.ID.eq(wordId))
            .fetchOne()
            ?.let(VocabularyJooqMapper::mapToEntity)
}