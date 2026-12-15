package ru.tlearn.dao

import ru.tlearn.dao.model.UserEntity

interface UserJooqDao {
    fun findOrCreateByEmail(email: String): UserEntity

    fun findSelectedVocabulary(userId: Int): Int?
}
