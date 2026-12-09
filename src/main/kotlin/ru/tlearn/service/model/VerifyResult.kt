package ru.tlearn.service.model

data class VerifyResult(
    val accessToken: String,
    val expiresIn: Int,
    val tokenType: String,
)
