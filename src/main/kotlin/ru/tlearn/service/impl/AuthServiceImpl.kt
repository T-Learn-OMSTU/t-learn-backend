package ru.tlearn.service.impl

import ru.tlearn.dal.AuthDal
import ru.tlearn.service.AuthService
import ru.tlearn.service.Hasher
import ru.tlearn.service.MailService
import ru.tlearn.service.TokenGenerator
import ru.tlearn.service.UserService
import ru.tlearn.service.model.SendOtpResult
import ru.tlearn.service.model.VerifyParams
import ru.tlearn.service.model.VerifyResult
import java.time.Duration
import java.util.UUID

class AuthServiceImpl(
    val authDal: AuthDal,
    val mailService: MailService,
    val userService: UserService,
    val tokenGenerator: TokenGenerator,
    val hasher: Hasher,
    val codeTtl: Duration,
    val retryAfter: Duration,
    val rateWindow: Duration,
    val maxSendsPerEmail: Int,
    val maxSendsPerIp: Int,
    val sessionTtl: Duration,
    val attemptsTtl: Duration,
    val maxAttempts: Int,
) : AuthService {
    init {
        requirePositive(codeTtl, "codeTtl")
        requirePositive(retryAfter, "retryAfter")
        requirePositive(rateWindow, "rateWindow")
        require(maxSendsPerEmail > 0) { "maxSendsPerEmail must be positive" }
        require(maxSendsPerIp > 0) { "maxSendsPerIp must be positive" }
        requirePositive(sessionTtl, "sessionTtl")
        requirePositive(attemptsTtl, "attemptsTtl")
        require(maxAttempts > 0) { "maxAttempts must be positive" }
        require(attemptsTtl >= codeTtl) { "attemptsTtl must be greater than or equal to codeTtl" }
    }

    override fun sendOtp(
        email: String,
        ip: String,
    ): SendOtpResult {
        val normalizedEmail = email.normalizeEmail()
        val requestId = UUID.randomUUID()

        authDal.acquireSendPermit(requestId, normalizedEmail, ip, retryAfter, rateWindow, maxSendsPerEmail, maxSendsPerIp)

        try {
            val code = tokenGenerator.generateOtp()
            val codeHash = hasher.hmacHash(code)

            authDal.createOrReplaceOtp(requestId, normalizedEmail, codeHash, codeTtl)
            mailService.sendOtp(normalizedEmail, code, codeTtl)

            return SendOtpResult(
                requestId = requestId,
                expiresIn = codeTtl.toSeconds().toInt(),
                retryAfter = retryAfter.toSeconds().toInt(),
            )
        } catch (ex: Exception) {
            try {
                authDal.cleanupFailedSend(requestId, normalizedEmail)
            } catch (cleanupError: Exception) {
                ex.addSuppressed(cleanupError)
            }

            throw ex
        }
    }

    override fun verify(verifyParams: VerifyParams): VerifyResult {
        val codeHash = hasher.hmacHash(verifyParams.code)

        val email = authDal.consumeOtp(verifyParams.requestId, codeHash, attemptsTtl, maxAttempts)

        val user = userService.findOrCreateByEmail(email)
        val token = tokenGenerator.generateOpaque()
        authDal.createSession(user.id, hasher.hmacHash(token), sessionTtl)

        return VerifyResult(
            accessToken = token,
            expiresIn = sessionTtl.toSeconds().toInt(),
            tokenType = "Bearer",
        )
    }

    override fun resolveUserId(rawToken: String): String? {
        val tokenHash = hasher.hmacHash(rawToken)

        return authDal.findUserIdByTokenHash(tokenHash)
    }

    private fun String.normalizeEmail(): String = this.trim().lowercase()

    private fun requirePositive(
        duration: Duration,
        name: String,
    ) {
        require(!duration.isZero && !duration.isNegative) { "$name must be positive" }
    }
}
