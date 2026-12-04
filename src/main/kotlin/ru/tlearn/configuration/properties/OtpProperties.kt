package ru.tlearn.configuration.properties

import kotlin.time.Duration

data class OtpProperties(
    val secret: String,
    val codeTtl: Duration,
    val retryAfter: Duration,
)
