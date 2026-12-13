package ru.tlearn.service

import ru.tlearn.service.model.SendOtpResult
import ru.tlearn.service.model.VerifyParams
import ru.tlearn.service.model.VerifyResult

interface AuthService {
    fun sendOtp(
        email: String,
        ip: String,
    ): SendOtpResult

    fun verify(verifyParams: VerifyParams): VerifyResult

    fun resolveUserId(rawToken: String): String?
}
