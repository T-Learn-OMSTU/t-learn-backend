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
        codeTtl: java.time.Duration,
    )

    fun cleanupFailedSend(
        requestId: UUID,
        email: String,
    )
}
