package ru.tlearn.dal.impl

import ru.tlearn.dal.AuthDal
import ru.tlearn.dao.AuthDao
import ru.tlearn.dao.model.OtpEntity
import ru.tlearn.dao.model.OtpSendPermitStatus
import ru.tlearn.service.model.OtpRateLimitExceededException
import java.time.Duration
import java.util.UUID

class AuthDalImpl(
    private val authDao: AuthDao,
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
                throw OtpRateLimitExceededException(
                    "Try later",
                )

            OtpSendPermitStatus.EMAIL_RATE_LIMIT_EXCEEDED,
            OtpSendPermitStatus.IP_RATE_LIMIT_EXCEEDED,
            ->
                throw OtpRateLimitExceededException(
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
}
