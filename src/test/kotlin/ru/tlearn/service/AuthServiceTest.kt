package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.anyInt
import org.mockito.Mockito.anyString
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import ru.tlearn.dal.AuthDal
import ru.tlearn.service.impl.AuthServiceImpl
import ru.tlearn.service.model.OtpRateLimitExceededException
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class AuthServiceTest {
    private val authDal = mock(AuthDal::class.java)
    private val mailService = mock(MailService::class.java)
    private val otpGenerator = mock(OtpGenerator::class.java)
    private val hasher = mock(Hasher::class.java)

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
        stubGeneratedCode()

        val result = authService.sendOtp(EMAIL, IP)

        assertEquals(codeTtl.toSeconds().toInt(), result.expiresIn)
        assertEquals(retryAfter.toSeconds().toInt(), result.retryAfter)
        verify(authDal).acquireSendPermit(
            eq(result.requestId),
            eq(EMAIL),
            eq(IP),
            eq(retryAfter),
            eq(rateWindow),
            eq(maxSendsPerEmail),
            eq(maxSendsPerIp),
        )
        verify(authDal).createOrReplaceOtp(
            eq(result.requestId),
            eq(EMAIL),
            eq(CODE_HASH),
            eq(codeTtl),
        )
        verify(mailService).sendOtp(EMAIL, CODE, codeTtl)
        verify(authDal, never()).cleanupFailedSend(any(UUID::class.java), anyString())
    }

    @Test
    fun `normalizes email before storage and delivery`() {
        stubGeneratedCode()

        val result = authService.sendOtp("  User@Example.COM  ", IP)

        verify(authDal).acquireSendPermit(
            eq(result.requestId),
            eq(EMAIL),
            eq(IP),
            eq(retryAfter),
            eq(rateWindow),
            eq(maxSendsPerEmail),
            eq(maxSendsPerIp),
        )
        verify(authDal).createOrReplaceOtp(
            eq(result.requestId),
            eq(EMAIL),
            eq(CODE_HASH),
            eq(codeTtl),
        )
        verify(mailService).sendOtp(EMAIL, CODE, codeTtl)
    }

    @Test
    fun `stores code hash and sends original code`() {
        stubGeneratedCode()

        authService.sendOtp(EMAIL, IP)

        val storedHash = ArgumentCaptor.forClass(String::class.java)
        verify(authDal).createOrReplaceOtp(
            any(UUID::class.java),
            eq(EMAIL),
            storedHash.capture(),
            eq(codeTtl),
        )

        assertEquals(CODE_HASH, storedHash.value)
        assertNotEquals(CODE, storedHash.value)
        verify(mailService).sendOtp(EMAIL, CODE, codeTtl)
    }

    @Test
    fun `propagates rate limit without generating or sending code`() {
        val exception = OtpRateLimitExceededException("Too many requests")
        doThrow(exception)
            .`when`(authDal)
            .acquireSendPermit(
                any(UUID::class.java),
                anyString(),
                anyString(),
                any(Duration::class.java),
                any(Duration::class.java),
                anyInt(),
                anyInt(),
            )

        val thrown = assertFailsWith<OtpRateLimitExceededException> { authService.sendOtp(EMAIL, IP) }

        assertSame(exception, thrown)
        verifyNoInteractions(otpGenerator, hasher, mailService)
        verify(authDal, never()).createOrReplaceOtp(
            any(UUID::class.java),
            anyString(),
            anyString(),
            any(Duration::class.java),
        )
        verify(authDal, never()).cleanupFailedSend(any(UUID::class.java), anyString())
    }

    @Test
    fun `cleans up when otp storage fails`() {
        stubGeneratedCode()
        val exception = IllegalStateException("redis is down")
        doThrow(exception)
            .`when`(authDal)
            .createOrReplaceOtp(
                any(UUID::class.java),
                anyString(),
                anyString(),
                any(Duration::class.java),
            )

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp("  User@Example.COM  ", IP) }

        assertSame(exception, thrown)
        val requestId = captureRequestIdFromOtpCreation()
        verify(authDal).cleanupFailedSend(requestId, EMAIL)
        verifyNoInteractions(mailService)
    }

    @Test
    fun `cleans up when email delivery fails`() {
        stubGeneratedCode()
        val exception = IllegalStateException("smtp is down")
        doThrow(exception).`when`(mailService).sendOtp(EMAIL, CODE, codeTtl)

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp(EMAIL, IP) }

        assertSame(exception, thrown)
        val requestId = captureRequestIdFromOtpCreation()
        verify(authDal).cleanupFailedSend(requestId, EMAIL)
    }

    @Test
    fun `keeps original exception when cleanup also fails`() {
        stubGeneratedCode()
        val sendException = IllegalStateException("smtp is down")
        val cleanupException = IllegalStateException("cleanup failed")
        doThrow(sendException).`when`(mailService).sendOtp(EMAIL, CODE, codeTtl)
        doThrow(cleanupException)
            .`when`(authDal)
            .cleanupFailedSend(any(UUID::class.java), anyString())

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp(EMAIL, IP) }

        assertSame(sendException, thrown)
        assertEquals(listOf(cleanupException), thrown.suppressed.toList())
    }

    private fun stubGeneratedCode() {
        `when`(otpGenerator.generate()).thenReturn(CODE)
        `when`(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
    }

    private fun captureRequestIdFromOtpCreation(): UUID {
        val requestId = ArgumentCaptor.forClass(UUID::class.java)
        verify(authDal).createOrReplaceOtp(
            requestId.capture(),
            eq(EMAIL),
            eq(CODE_HASH),
            eq(codeTtl),
        )

        return requestId.value
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val IP = "203.0.113.7"
        const val CODE = "123456"
        const val CODE_HASH = "hashed-code"
    }
}
