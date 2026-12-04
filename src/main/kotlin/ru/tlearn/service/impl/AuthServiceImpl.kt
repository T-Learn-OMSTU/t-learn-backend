package ru.tlearn.service.impl

import ru.tlearn.dal.AuthDal
import ru.tlearn.service.AuthService
import ru.tlearn.service.Hasher
import ru.tlearn.service.OtpGenerator
import ru.tlearn.service.model.SendOtpResult
import java.util.UUID
import java.time.Duration

class AuthServiceImpl(
    val authDal: AuthDal,
    val otpGenerator: OtpGenerator,
    val hasher: Hasher,
    val codeTtl: Duration,
    val retryAfter: Duration
) : AuthService {
    override fun sendOtp(email: String) : SendOtpResult {
        val normalizedEmail = email.normalizeEmail()

        val requestId = UUID.randomUUID()
        val code = otpGenerator.generate()
        val codeHash = hasher.hmacHash(code)

        authDal.saveOtp(requestId, normalizedEmail, codeHash, codeTtl)
        authDal.sendOtp(normalizedEmail, code)

        return SendOtpResult(
            requestId = requestId,
            expiresIn = codeTtl.toSeconds().toInt(),
            retryAfter = retryAfter.toSeconds().toInt()
        )
    }

    private fun String.normalizeEmail(): String {
        return this.trim().lowercase()
    }
}