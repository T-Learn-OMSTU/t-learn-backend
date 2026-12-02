package ru.tlearn.service.impl

import ru.tlearn.dal.UserDal
import ru.tlearn.service.UserService
import ru.tlearn.service.model.User

class UserServiceImpl(
    private val userDal: UserDal,
) : UserService {
    private fun String.normalizeEmail(): String = this.trim().lowercase()

    override fun findOrCreateByEmail(email: String): User = userDal.findOrCreateByEmail(email.normalizeEmail())
}
