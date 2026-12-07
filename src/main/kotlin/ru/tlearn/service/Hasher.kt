package ru.tlearn.service

interface Hasher {
    fun hmacHash(s: String): String

    fun hmacEquals(
        s: String,
        expectedHash: String,
    ): Boolean
}
