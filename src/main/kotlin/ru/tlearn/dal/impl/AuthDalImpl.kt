package ru.tlearn.dal.impl

import ru.tlearn.dal.AuthDal
import ru.tlearn.dao.AuthDao
import ru.tlearn.dao.SessionStore
import ru.tlearn.dao.model.OtpConsumeResult
import ru.tlearn.dao.model.OtpEntity
import ru.tlearn.dao.model.OtpSendPermitStatus
import ru.tlearn.service.model.OtpExpiredException
import ru.tlearn.service.model.OtpInvalidException
import ru.tlearn.service.model.OtpSendRateLimitExceededException
import ru.tlearn.service.model.OtpVerifyRateLimitExceededException
import java.time.Duration
import java.util.UUID

class AuthDalImpl(
    private val authDao: AuthDao,
    private val sessionStore: SessionStore,
) : AuthDal {
    override fun acquireSendPermit(
        requestId: UUID,
        email: String,
        ip: String,
        retryAfter: Duration,
        rateWindow: Duration,
        maxSendsPerEmail: Int,
        maxSendsPerIp: Int,
    ) {
        val status =
            authDao.acquireSendPermit(
                requestId,
                email,
                ip,
                retryAfter,
                rateWindow,
                maxSendsPerEmail,
                maxSendsPerIp,
            )

        when (status) {
            OtpSendPermitStatus.ALLOWED -> Unit

            OtpSendPermitStatus.RETRY_AFTER ->
                throw OtpSendRateLimitExceededException(
                    "Try later",
                )

            OtpSendPermitStatus.EMAIL_RATE_LIMIT_EXCEEDED,
            OtpSendPermitStatus.IP_RATE_LIMIT_EXCEEDED,
            ->
                throw OtpSendRateLimitExceededException(
                    "Too many requests",
                )
        }
    }

    override fun createOrReplaceOtp(
        requestId: UUID,
        email: String,
        hash: String,
        codeTtl: Duration,
    ) {
        authDao.createOrReplaceOtp(
            entity =
                OtpEntity(
                    requestId = requestId,
                    email = email,
                    codeHash = hash,
                ),
            ttl = codeTtl,
        )
    }

    override fun cleanupFailedSend(
        requestId: UUID,
        email: String,
    ) {
        authDao.cleanupFailedSend(requestId, email)
    }

    override fun consumeOtp(
        requestId: UUID,
        codeHash: String,
        attemptsTtl: Duration,
        maxAttempts: Int,
    ): String {
        val email =
            when (val result = authDao.consumeOtp(requestId, codeHash, attemptsTtl, maxAttempts)) {
                is OtpConsumeResult.Success -> result.email
                OtpConsumeResult.Invalid -> throw OtpInvalidException("Invalid code")
                OtpConsumeResult.TooManyAttempts -> throw OtpVerifyRateLimitExceededException("Rate limit exceeded")
                OtpConsumeResult.Expired -> throw OtpExpiredException("Expired")
            }

        return email
    }

    override fun createSession(
        userId: Int,
        tokenHash: String,
        sessionTtl: Duration,
    ) {
        sessionStore.createSession(userId, tokenHash, sessionTtl)
    }

    override fun findUserIdByTokenHash(tokenHash: String): String? = sessionStore.findByTokenHash(tokenHash)
}
