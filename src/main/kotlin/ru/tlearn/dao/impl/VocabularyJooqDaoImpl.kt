package ru.tlearn.dao.impl

import org.jooq.DSLContext
import org.jooq.impl.DSL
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

    override fun getWords(
        vocabularyId: Int,
        afterWordId: Int?,
        limit: Int,
    ): List<WordEntity> {
        val afterIdCond =
            afterWordId
                ?.let { wordId -> WORDS.ID.gt(wordId) }
                ?: DSL.noCondition()

        return dsl
            .selectFrom(WORDS)
            .where(WORDS.VOCABULARY_ID.eq(vocabularyId))
            .and(afterIdCond)
            .orderBy(WORDS.ID.asc())
            .limit(limit)
            .fetch()
            .map(VocabularyJooqMapper::mapToEntity)
    }

    override fun isWordBelongsToVocabulary(
        wordId: Int,
        vocabularyId: Int,
    ): Boolean =
        dsl.fetchExists(
            WORDS,
            WORDS.ID.eq(wordId),
            WORDS.VOCABULARY_ID.eq(vocabularyId),
        )
}
