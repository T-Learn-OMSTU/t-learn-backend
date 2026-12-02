package ru.tlearn.service

import ru.tlearn.service.model.User

interface UserService {
    fun findOrCreateByEmail(email: String): User
}
