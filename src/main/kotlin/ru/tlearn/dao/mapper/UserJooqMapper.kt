package ru.tlearn.dao.mapper

import ru.tlearn.dao.model.UserEntity
import ru.tlearn.jooq.tables.records.UsersRecord

object UserJooqMapper {
    fun mapToEntity(record: UsersRecord): UserEntity =
        UserEntity(
            id = record.id!!,
            email = record.email!!,
            role = record.role!!.literal,
            vocab = record.vocab!!,
        )
}
