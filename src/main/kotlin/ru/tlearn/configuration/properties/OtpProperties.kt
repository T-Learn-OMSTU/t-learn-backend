package ru.tlearn.configuration.properties

import java.time.Duration

data class OtpProperties(
    val secret: String,
    val codeTtl: Duration,
    val retryAfter: Duration,
    val rateWindow: Duration,
    val maxSendsPerEmail: Int,
    val maxSendsPerIp: Int,
    val tokenTtl: Duration,
    val attemptsTtl: Duration,
    val maxAttempts: Int,
)
