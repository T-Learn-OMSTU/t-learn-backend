package ru.tlearn.service.impl

import ru.tlearn.dal.UserDal
import ru.tlearn.service.UserLearningService
import ru.tlearn.service.UserService
import ru.tlearn.service.model.User
import ru.tlearn.service.model.UserNotFoundException

class UserServiceImpl(
    private val userDal: UserDal,
) : UserService, UserLearningService {
    private fun String.normalizeEmail(): String = this.trim().lowercase()

    override fun findOrCreateByEmail(email: String): User = userDal.findOrCreateByEmail(email.normalizeEmail())

    override fun getSelectedVocabulary(userId: Int): Int =
        userDal.findSelectedVocabulary(userId) ?: throw UserNotFoundException(userId)
}
