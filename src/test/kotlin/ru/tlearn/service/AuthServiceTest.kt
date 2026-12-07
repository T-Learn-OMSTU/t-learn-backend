package ru.tlearn.service

import org.junit.jupiter.api.Test
import ru.tlearn.dal.AuthDal
import ru.tlearn.service.impl.AuthServiceImpl
import ru.tlearn.service.model.OtpRateLimitExceededException
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AuthServiceTest {
    private val authDal = CapturingAuthDal()
    private val mailService = CapturingMailService()
    private val otpGenerator = StubOtpGenerator(CODE)
    private val hasher = StubHasher()

    private val codeTtl = Duration.ofMinutes(5)
    private val retryAfter = Duration.ofSeconds(60)
    private val rateWindow = Duration.ofHours(1)
    private val maxSendsPerEmail = 5
    private val maxSendsPerIp = 20

    private val authService =
        AuthServiceImpl(
            authDal = authDal,
            mailService = mailService,
            otpGenerator = otpGenerator,
            hasher = hasher,
            codeTtl = codeTtl,
            retryAfter = retryAfter,
            rateWindow = rateWindow,
            maxSendsPerEmail = maxSendsPerEmail,
            maxSendsPerIp = maxSendsPerIp,
        )

    @Test
    fun `returns request metadata and passes request id to dal`() {
        val result = authService.sendOtp(EMAIL, IP)

        assertEquals(codeTtl.toSeconds().toInt(), result.expiresIn)
        assertEquals(retryAfter.toSeconds().toInt(), result.retryAfter)

        val permit = authDal.permits.single()
        assertEquals(result.requestId, permit.requestId)
        assertEquals(EMAIL, permit.email)
        assertEquals(IP, permit.ip)
        assertEquals(retryAfter, permit.retryAfter)
        assertEquals(rateWindow, permit.rateWindow)
        assertEquals(maxSendsPerEmail, permit.maxSendsPerEmail)
        assertEquals(maxSendsPerIp, permit.maxSendsPerIp)

        val otp = authDal.otps.single()
        assertEquals(result.requestId, otp.requestId)
        assertEquals(EMAIL, otp.email)
        assertEquals(CODE_HASH, otp.hash)
        assertEquals(codeTtl, otp.codeTtl)

        val sent = mailService.sent.single()
        assertEquals(EMAIL, sent.email)
        assertEquals(CODE, sent.code)
        assertEquals(codeTtl, sent.expirationTime)

        assertTrue(authDal.cleanups.isEmpty())
    }

    @Test
    fun `normalizes email before storage and delivery`() {
        authService.sendOtp("  User@Example.COM  ", IP)

        assertEquals(EMAIL, authDal.permits.single().email)
        assertEquals(EMAIL, authDal.otps.single().email)
        assertEquals(EMAIL, mailService.sent.single().email)
    }

    @Test
    fun `stores code hash and sends original code`() {
        authService.sendOtp(EMAIL, IP)

        assertEquals(listOf(CODE), hasher.hashedValues)

        val otp = authDal.otps.single()
        assertEquals(CODE_HASH, otp.hash)
        assertNotEquals(CODE, otp.hash)

        assertEquals(CODE, mailService.sent.single().code)
    }

    @Test
    fun `propagates rate limit without generating or sending code`() {
        val exception = OtpRateLimitExceededException("Too many requests")
        authDal.permitError = exception

        val thrown = assertFailsWith<OtpRateLimitExceededException> { authService.sendOtp(EMAIL, IP) }

        assertSame(exception, thrown)
        assertEquals(0, otpGenerator.calls)
        assertTrue(hasher.hashedValues.isEmpty())
        assertTrue(authDal.otps.isEmpty())
        assertTrue(mailService.sent.isEmpty())
        assertTrue(authDal.cleanups.isEmpty())
    }

    @Test
    fun `cleans up when otp storage fails`() {
        val exception = IllegalStateException("redis is down")
        authDal.createError = exception

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp("  User@Example.COM  ", IP) }

        assertSame(exception, thrown)
        val cleanup = authDal.cleanups.single()
        assertEquals(authDal.permits.single().requestId, cleanup.requestId)
        assertEquals(EMAIL, cleanup.email)
        assertTrue(mailService.sent.isEmpty())
    }

    @Test
    fun `cleans up when email delivery fails`() {
        val exception = IllegalStateException("smtp is down")
        mailService.error = exception

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp(EMAIL, IP) }

        assertSame(exception, thrown)
        val cleanup = authDal.cleanups.single()
        assertEquals(authDal.otps.single().requestId, cleanup.requestId)
        assertEquals(EMAIL, cleanup.email)
    }

    @Test
    fun `keeps original exception when cleanup also fails`() {
        val sendException = IllegalStateException("smtp is down")
        val cleanupException = IllegalStateException("cleanup failed")
        mailService.error = sendException
        authDal.cleanupError = cleanupException

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp(EMAIL, IP) }

        assertSame(sendException, thrown)
        assertEquals(listOf(cleanupException), thrown.suppressed.toList())
    }

    private data class PermitCall(
        val requestId: UUID,
        val email: String,
        val ip: String,
        val retryAfter: Duration,
        val rateWindow: Duration,
        val maxSendsPerEmail: Int,
        val maxSendsPerIp: Int,
    )

    private data class OtpCall(
        val requestId: UUID,
        val email: String,
        val hash: String,
        val codeTtl: Duration,
    )

    private data class CleanupCall(
        val requestId: UUID,
        val email: String,
    )

    private data class SentOtp(
        val email: String,
        val code: String,
        val expirationTime: Duration,
    )

    private class CapturingAuthDal : AuthDal {
        var permitError: RuntimeException? = null
        var createError: RuntimeException? = null
        var cleanupError: RuntimeException? = null

        val permits = mutableListOf<PermitCall>()
        val otps = mutableListOf<OtpCall>()
        val cleanups = mutableListOf<CleanupCall>()

        override fun acquireSendPermit(
            requestId: UUID,
            email: String,
            ip: String,
            retryAfter: Duration,
            rateWindow: Duration,
            maxSendsPerEmail: Int,
            maxSendsPerIp: Int,
        ) {
            permitError?.let { throw it }
            permits += PermitCall(requestId, email, ip, retryAfter, rateWindow, maxSendsPerEmail, maxSendsPerIp)
        }

        override fun createOrReplaceOtp(
            requestId: UUID,
            email: String,
            hash: String,
            codeTtl: Duration,
        ) {
            createError?.let { throw it }
            otps += OtpCall(requestId, email, hash, codeTtl)
        }

        override fun cleanupFailedSend(
            requestId: UUID,
            email: String,
        ) {
            cleanupError?.let { throw it }
            cleanups += CleanupCall(requestId, email)
        }
    }

    private class CapturingMailService : MailService {
        var error: RuntimeException? = null

        val sent = mutableListOf<SentOtp>()

        override fun sendOtp(
            email: String,
            code: String,
            expirationTime: Duration,
        ) {
            error?.let { throw it }
            sent += SentOtp(email, code, expirationTime)
        }
    }

    private class StubOtpGenerator(
        private val code: String,
    ) : OtpGenerator {
        var calls = 0
            private set

        override fun generate(): String {
            calls++
            return code
        }
    }

    private class StubHasher : Hasher {
        val hashedValues = mutableListOf<String>()

        override fun hmacHash(s: String): String {
            hashedValues += s
            return CODE_HASH
        }

        override fun hmacEquals(
            s: String,
            expectedHash: String,
        ): Boolean = false
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val IP = "203.0.113.7"
        const val CODE = "123456"
        const val CODE_HASH = "hashed-code"
    }
}
