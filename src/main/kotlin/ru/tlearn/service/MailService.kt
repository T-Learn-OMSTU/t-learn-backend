package ru.tlearn.service

import java.time.Duration

interface MailService {
    fun sendOtp(
        email: String,
        code: String,
        expirationTime: Duration,
    )
}
