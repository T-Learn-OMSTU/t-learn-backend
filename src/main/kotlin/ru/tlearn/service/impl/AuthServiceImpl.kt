package ru.tlearn.service.impl

import ru.tlearn.dal.AuthDal
import ru.tlearn.service.AuthService
import ru.tlearn.service.Hasher
import ru.tlearn.service.MailService
import ru.tlearn.service.OtpGenerator
import ru.tlearn.service.model.SendOtpResult
import java.time.Duration
import java.util.UUID

class AuthServiceImpl(
    val authDal: AuthDal,
    val mailService: MailService,
    val otpGenerator: OtpGenerator,
    val hasher: Hasher,
    val codeTtl: Duration,
    val retryAfter: Duration,
    val rateWindow: Duration,
    val maxSendsPerEmail: Int,
    val maxSendsPerIp: Int,
) : AuthService {
    override fun sendOtp(
        email: String,
        ip: String,
    ): SendOtpResult {
        val normalizedEmail = email.normalizeEmail()
        val requestId = UUID.randomUUID()

        authDal.acquireSendPermit(requestId, normalizedEmail, ip, retryAfter, rateWindow, maxSendsPerEmail, maxSendsPerIp)

        try {
            val code = otpGenerator.generate()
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

    private fun String.normalizeEmail(): String = this.trim().lowercase()
}
