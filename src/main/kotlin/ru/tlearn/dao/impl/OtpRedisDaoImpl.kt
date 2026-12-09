package ru.tlearn.dao.impl

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import ru.tlearn.dao.AuthDao
import ru.tlearn.dao.OtpKeys
import ru.tlearn.dao.OtpQueries
import ru.tlearn.dao.model.OtpConsumeResult
import ru.tlearn.dao.model.OtpEntity
import ru.tlearn.dao.model.OtpSendPermitStatus
import java.time.Duration
import java.util.UUID

class OtpRedisDaoImpl(
    private val redis: StringRedisTemplate,
) : AuthDao {
    override fun acquireSendPermit(
        requestId: UUID,
        email: String,
        ip: String,
        retryAfter: Duration,
        rateWindow: Duration,
        maxSendsPerEmail: Int,
        maxSendsPerIp: Int,
    ): OtpSendPermitStatus {
        val result =
            redis.execute(
                DefaultRedisScript(OtpQueries.ACQUIRE_SEND_PERMIT_SCRIPT.trimIndent(), Long::class.java),
                listOf(
                    OtpKeys.retryKey(email),
                    OtpKeys.emailRateKey(email),
                    OtpKeys.ipRateKey(ip),
                ),
                requestId.toString(),
                retryAfter.toMillis().toString(),
                rateWindow.seconds.toString(),
                maxSendsPerEmail.toString(),
                maxSendsPerIp.toString(),
            ) ?: error("No result returned")

        return when (result) {
            0L -> OtpSendPermitStatus.ALLOWED
            1L -> OtpSendPermitStatus.RETRY_AFTER
            2L -> OtpSendPermitStatus.EMAIL_RATE_LIMIT_EXCEEDED
            3L -> OtpSendPermitStatus.IP_RATE_LIMIT_EXCEEDED
            else -> error("Unknown result: $result")
        }
    }

    override fun createOrReplaceOtp(
        entity: OtpEntity,
        ttl: Duration,
    ) {
        redis.execute(
            DefaultRedisScript(OtpQueries.CREATE_OR_REPLACE_OTP_SCRIPT.trimIndent(), Long::class.java),
            listOf(
                OtpKeys.currentKey(entity.email),
                OtpKeys.requestKey(entity.requestId),
            ),
            entity.requestId.toString(),
            entity.email,
            entity.codeHash,
            ttl.toMillis().toString(),
        )
    }

    override fun cleanupFailedSend(
        requestId: UUID,
        email: String,
    ) {
        redis.execute(
            DefaultRedisScript(OtpQueries.CLEANUP_FAILED_SEND_SCRIPT.trimIndent(), Long::class.java),
            listOf(
                OtpKeys.requestKey(requestId),
                OtpKeys.attemptsKey(requestId),
                OtpKeys.currentKey(email),
                OtpKeys.retryKey(email),
            ),
            requestId.toString(),
        )
    }

    override fun findByRequestId(requestId: UUID): OtpEntity? {
        val fields =
            redis
                .opsForHash<String, String>()
                .entries(OtpKeys.requestKey(requestId))

        if (fields.isEmpty()) {
            return null
        }

        return OtpEntity(
            requestId = requestId,
            email = fields.getValue("email"),
            codeHash = fields.getValue("code_hash"),
        )
    }

    override fun consumeOtp(
        requestId: UUID,
        codeHash: String,
        attemptsTtl: Duration,
        maxAttempts: Int
    ): OtpConsumeResult {
        val result = redis.execute(
            DefaultRedisScript(OtpQueries.CONSUME_OTP_SCRIPT.trimIndent(), List::class.java),
            listOf(
                OtpKeys.requestKey(requestId),
                OtpKeys.attemptsKey(requestId),
            ),
            requestId.toString(),
            codeHash,
            maxAttempts.toString(),
            attemptsTtl.toMillis().toString(),
        ) ?: return OtpConsumeResult.Expired

        return when (result[0]) {
            "SUCCESS"           -> OtpConsumeResult.Success(email = result[1] as String)
            "INVALID"           -> OtpConsumeResult.Invalid
            "EXPIRED"           -> OtpConsumeResult.Expired
            "TOO_MANY_ATTEMPTS" -> OtpConsumeResult.TooManyAttempts
            else                -> error("Unknown consumeOtp status: ${result[0]}")
        }
    }
}
