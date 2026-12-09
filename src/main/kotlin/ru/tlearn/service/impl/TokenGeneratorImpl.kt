package ru.tlearn.service.impl

import ru.tlearn.service.TokenGenerator
import java.security.SecureRandom
import java.util.Base64

class TokenGeneratorImpl : TokenGenerator {
    private val random = SecureRandom()

    override fun generateOtp(): String = random.nextInt(1_000_000).toString().padStart(6, '0')

    override fun generateOpaque(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
