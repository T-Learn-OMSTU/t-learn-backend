package ru.tlearn.service.model

class UserNotFoundException(
    userId: Int,
) : RuntimeException("User $userId not found")
