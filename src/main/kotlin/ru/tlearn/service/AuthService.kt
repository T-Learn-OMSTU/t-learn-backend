package ru.tlearn.service

import ru.tlearn.service.model.SendOtpResult

interface AuthService {
    fun sendOtp(
        email: String,
        ip: String,
    ): SendOtpResult
}
