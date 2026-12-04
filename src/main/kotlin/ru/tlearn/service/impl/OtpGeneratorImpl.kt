package ru.tlearn.service.impl

import ru.tlearn.service.OtpGenerator
import java.security.SecureRandom

class OtpGeneratorImpl : OtpGenerator {
    private val random = SecureRandom()

    override fun generate(): String {
        return random.nextInt(1_000_000).toString().padStart(6, '0')
    }
}