package ru.tlearn.dao

import java.util.UUID

object OtpKeys {
    fun requestKey(requestId: UUID) = "otp:req:$requestId"

    fun attemptsKey(requestId: UUID) = "otp:attempts:$requestId"

    fun currentKey(email: String) = "otp:current:$email"

    fun retryKey(email: String) = "otp:retry:$email"

    fun emailRateKey(email: String) = "otp:rate:send:email:$email"

    fun ipRateKey(ip: String) = "otp:rate:send:ip:$ip"
}
