package ru.tlearn.service.model

data class User(
    val id: Int,
    val email: String,
    val role: UserRole,
    val vocab: Int,
)
