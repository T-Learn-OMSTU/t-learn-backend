package ru.tlearn.dao

import java.time.Duration

interface SessionStore {
    fun createSession(
        userId: Int,
        tokenHash: String,
        sessionTtl: Duration,
    )

    fun findByTokenHash(tokenHash: String): String?
}
