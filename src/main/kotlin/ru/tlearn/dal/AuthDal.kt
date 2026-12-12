package ru.tlearn.dal

import java.time.Duration
import java.util.UUID

interface AuthDal {
    fun acquireSendPermit(
        requestId: UUID,
        email: String,
        ip: String,
        retryAfter: Duration,
        rateWindow: Duration,
        maxSendsPerEmail: Int,
        maxSendsPerIp: Int,
    )

    fun createOrReplaceOtp(
        requestId: UUID,
        email: String,
        hash: String,
        codeTtl: Duration,
    )

    fun cleanupFailedSend(
        requestId: UUID,
        email: String,
    )

    fun consumeOtp(
        requestId: UUID,
        codeHash: String,
        attemptsTtl: Duration,
        maxAttempts: Int,
    ): String

    fun createSession(
        userId: Int,
        tokenHash: String,
        sessionTtl: Duration,
    )

    fun findUserIdByTokenHash(tokenHash: String): String?
}
