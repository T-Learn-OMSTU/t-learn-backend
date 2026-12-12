package ru.tlearn.dao

import ru.tlearn.dao.model.OtpConsumeResult
import ru.tlearn.dao.model.OtpEntity
import ru.tlearn.dao.model.OtpSendPermitStatus
import java.time.Duration
import java.util.UUID

interface AuthDao {
    fun acquireSendPermit(
        requestId: UUID,
        email: String,
        ip: String,
        retryAfter: Duration,
        rateWindow: Duration,
        maxSendsPerEmail: Int,
        maxSendsPerIp: Int,
    ): OtpSendPermitStatus

    fun createOrReplaceOtp(
        entity: OtpEntity,
        ttl: Duration,
    )

    fun cleanupFailedSend(
        requestId: UUID,
        email: String,
    )

    fun findByRequestId(requestId: UUID): OtpEntity?

    fun consumeOtp(
        requestId: UUID,
        codeHash: String,
        attemptsTtl: Duration,
        maxAttempts: Int,
    ): OtpConsumeResult
}
