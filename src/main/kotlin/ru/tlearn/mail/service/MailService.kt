package ru.tlearn.mail.service

import kotlin.time.Duration

interface MailService {
    fun sendOtp(
        email: String,
        code: String,
        expirationTime: Duration,
    )
}
