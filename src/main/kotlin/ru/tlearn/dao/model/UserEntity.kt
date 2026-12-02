package ru.tlearn.dao.model

data class UserEntity(
    val id: Int,
    val email: String,
    val role: String,
    val vocab: Int,
)
