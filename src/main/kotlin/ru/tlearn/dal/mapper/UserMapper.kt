package ru.tlearn.dal.mapper

import ru.tlearn.dao.model.UserEntity
import ru.tlearn.service.model.User
import ru.tlearn.service.model.UserRole

object UserMapper {
    fun mapToRole(role: String): UserRole = UserRole.valueOf(role)

    fun mapToUser(userEntity: UserEntity): User =
        User(
            id = userEntity.id,
            email = userEntity.email,
            role = mapToRole(userEntity.role),
            vocab = userEntity.vocab,
        )
}
