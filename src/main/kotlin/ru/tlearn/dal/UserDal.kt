package ru.tlearn.dal

import ru.tlearn.service.model.User

interface UserDal {
    fun findOrCreateByEmail(email: String): User

    fun findSelectedVocabulary(userId: Int): Int?
}
