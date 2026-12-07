package ru.tlearn.service.impl

import ru.tlearn.service.Hasher
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class HmacHasherImpl(
    secret: String,
) : Hasher {
    private companion object {
        const val ALGORITHM = "HmacSHA256"
    }

    private val secretKey =
        SecretKeySpec(
            Base64.getDecoder().decode(secret).also {
                require(it.size >= 32) {
                    "HMAC secret must contain at least 32 bytes"
                }
            },
            ALGORITHM,
        )

    override fun hmacHash(s: String): String {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(secretKey)

        val hash = mac.doFinal(s.toByteArray(Charsets.UTF_8))

        return Base64.getEncoder().encodeToString(hash)
    }

    override fun hmacEquals(
        s: String,
        expectedHash: String,
    ): Boolean =
        MessageDigest.isEqual(
            hmacHash(s).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
}
