package ru.tlearn.dao.impl

import org.jooq.DSLContext
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.dao.mapper.UserJooqMapper
import ru.tlearn.dao.model.UserEntity
import ru.tlearn.jooq.tables.references.USERS

class UserJooqDaoImpl(
    private val dsl: DSLContext,
) : UserJooqDao {
    private fun findByEmail(email: String): UserEntity? =
        dsl
            .selectFrom(USERS)
            .where(USERS.EMAIL.eq(email))
            .fetchOne()
            ?.let(UserJooqMapper::mapToEntity)

    private fun insertIfNotExist(email: String): UserEntity? =
        dsl
            .insertInto(USERS)
            .set(USERS.EMAIL, email)
            .onConflict(USERS.EMAIL)
            .doNothing()
            .returning()
            .fetchOne()
            ?.let(UserJooqMapper::mapToEntity)

    override fun findOrCreateByEmail(email: String): UserEntity =
        insertIfNotExist(email)
            ?: findByEmail(email)
            ?: error("Failed to find user by email: $email")

    override fun findSelectedVocabulary(userId: Int): Int? =
        dsl
            .select(USERS.VOCAB)
            .from(USERS)
            .where(USERS.ID.eq(userId))
            .fetchOne(USERS.VOCAB)
}
