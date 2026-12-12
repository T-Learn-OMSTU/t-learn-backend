package ru.tlearn.service

interface Hasher {
    fun hmacHash(s: String): String
}
