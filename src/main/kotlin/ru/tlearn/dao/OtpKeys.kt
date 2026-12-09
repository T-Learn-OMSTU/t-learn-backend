package ru.tlearn.dao

import java.util.UUID

object OtpKeys {
    const val REQUEST_PREFIX = "otp:req:"
    const val ATTEMPTS_PREFIX = "otp:attempts:"
    const val CURRENT_PREFIX = "otp:current:"
    const val RETRY_PREFIX = "otp:retry:"
    const val EMAIL_RATE_PREFIX = "otp:rate:send:email:"
    const val IP_RATE_PREFIX = "otp:rate:send:ip:"
    const val SESSION_PREFIX = "session:"

    fun requestKey(requestId: UUID) = "$REQUEST_PREFIX$requestId"

    fun attemptsKey(requestId: UUID) = "$ATTEMPTS_PREFIX$requestId"

    fun currentKey(email: String) = "$CURRENT_PREFIX$email"

    fun retryKey(email: String) = "$RETRY_PREFIX$email"

    fun emailRateKey(email: String) = "$EMAIL_RATE_PREFIX$email"

    fun ipRateKey(ip: String) = "$IP_RATE_PREFIX$ip"

    fun sessionKey(tokenHash: String) = "$SESSION_PREFIX$tokenHash"
}
