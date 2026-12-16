package ru.tlearn.dal.impl

import ru.tlearn.dal.UserDal
import ru.tlearn.dal.mapper.UserMapper.mapToUser
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.service.model.User

class UserDalImpl(
    private val userJooqDao: UserJooqDao,
) : UserDal {
    override fun findOrCreateByEmail(email: String): User = mapToUser(userJooqDao.findOrCreateByEmail(email))

    override fun findSelectedVocabulary(userId: Int): Int? = userJooqDao.findSelectedVocabulary(userId)
}
