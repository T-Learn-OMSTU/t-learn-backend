package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import ru.tlearn.dal.AuthDal
import ru.tlearn.service.impl.AuthServiceImpl
import ru.tlearn.service.model.OtpExpiredException
import ru.tlearn.service.model.OtpInvalidException
import ru.tlearn.service.model.OtpSendRateLimitExceededException
import ru.tlearn.service.model.OtpVerifyRateLimitExceededException
import ru.tlearn.service.model.User
import ru.tlearn.service.model.UserRole
import ru.tlearn.service.model.VerifyParams
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class AuthServiceTest {
    private val authDal = mock<AuthDal>()
    private val mailService = mock<MailService>()
    private val userService = mock<UserService>()
    private val tokenGenerator = mock<TokenGenerator>()
    private val hasher = mock<Hasher>()

    private val codeTtl = Duration.ofMinutes(5)
    private val retryAfter = Duration.ofSeconds(60)
    private val rateWindow = Duration.ofHours(1)
    private val maxSendsPerEmail = 5
    private val maxSendsPerIp = 20
    private val sessionTtl = Duration.ofDays(30)
    private val attemptsTtl = Duration.ofMinutes(15)
    private val maxAttempts = 5

    private val authService =
        AuthServiceImpl(
            authDal = authDal,
            mailService = mailService,
            userService = userService,
            tokenGenerator = tokenGenerator,
            hasher = hasher,
            codeTtl = codeTtl,
            retryAfter = retryAfter,
            rateWindow = rateWindow,
            maxSendsPerEmail = maxSendsPerEmail,
            maxSendsPerIp = maxSendsPerIp,
            sessionTtl = sessionTtl,
            attemptsTtl = attemptsTtl,
            maxAttempts = maxAttempts,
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
        verify(authDal, never()).cleanupFailedSend(any(), any())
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

        val storedHash = argumentCaptor<String>()
        verify(authDal).createOrReplaceOtp(
            any(),
            eq(EMAIL),
            storedHash.capture(),
            eq(codeTtl),
        )

        assertEquals(CODE_HASH, storedHash.firstValue)
        assertNotEquals(CODE, storedHash.firstValue)
        verify(mailService).sendOtp(EMAIL, CODE, codeTtl)
    }

    @Test
    fun `propagates rate limit without generating or sending code`() {
        val exception = OtpSendRateLimitExceededException("Too many requests")
        doThrow(exception)
            .whenever(authDal)
            .acquireSendPermit(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
            )

        val thrown = assertFailsWith<OtpSendRateLimitExceededException> { authService.sendOtp(EMAIL, IP) }

        assertSame(exception, thrown)
        verifyNoInteractions(userService, tokenGenerator, hasher, mailService)
        verify(authDal, never()).createOrReplaceOtp(any(), any(), any(), any())
        verify(authDal, never()).cleanupFailedSend(any(), any())
    }

    @Test
    fun `cleans up when otp storage fails`() {
        stubGeneratedCode()
        val exception = IllegalStateException("redis is down")
        doThrow(exception)
            .whenever(authDal)
            .createOrReplaceOtp(
                any(),
                any(),
                any(),
                any(),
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
        doThrow(exception).whenever(mailService).sendOtp(EMAIL, CODE, codeTtl)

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
        doThrow(sendException).whenever(mailService).sendOtp(EMAIL, CODE, codeTtl)
        doThrow(cleanupException).whenever(authDal).cleanupFailedSend(any(), any())

        val thrown = assertFailsWith<IllegalStateException> { authService.sendOtp(EMAIL, IP) }

        assertSame(sendException, thrown)
        assertEquals(listOf(cleanupException), thrown.suppressed.toList())
    }

    @Test
    fun `verify consumes otp and creates session with hashed token`() {
        stubVerifySuccess()

        val result = authService.verify(VerifyParams(REQUEST_ID, CODE))

        assertEquals(TOKEN, result.accessToken)
        assertEquals(sessionTtl.toSeconds().toInt(), result.expiresIn)
        assertEquals("Bearer", result.tokenType)
        verify(hasher).hmacHash(CODE)
        verify(hasher).hmacHash(TOKEN)
        verify(authDal).consumeOtp(REQUEST_ID, CODE_HASH, attemptsTtl, maxAttempts)
        verify(userService).findOrCreateByEmail(EMAIL)
        verify(tokenGenerator).generateOpaque()
        verify(authDal).createSession(USER_ID, TOKEN_HASH, sessionTtl)
    }

    @Test
    fun `verify does not create user or session when otp is invalid`() {
        whenever(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
        whenever(authDal.consumeOtp(REQUEST_ID, CODE_HASH, attemptsTtl, maxAttempts))
            .thenThrow(OtpInvalidException("Invalid code"))

        assertFailsWith<OtpInvalidException> {
            authService.verify(VerifyParams(REQUEST_ID, CODE))
        }

        verifyNoInteractions(userService, tokenGenerator)
        verify(authDal, never()).createSession(any(), any(), any())
    }

    @Test
    fun `verify propagates expired otp`() {
        whenever(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
        whenever(authDal.consumeOtp(REQUEST_ID, CODE_HASH, attemptsTtl, maxAttempts))
            .thenThrow(OtpExpiredException("Expired"))

        assertFailsWith<OtpExpiredException> {
            authService.verify(VerifyParams(REQUEST_ID, CODE))
        }

        verifyNoInteractions(userService, tokenGenerator)
        verify(authDal, never()).createSession(any(), any(), any())
    }

    @Test
    fun `verify propagates too many attempts`() {
        whenever(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
        whenever(authDal.consumeOtp(REQUEST_ID, CODE_HASH, attemptsTtl, maxAttempts))
            .thenThrow(OtpVerifyRateLimitExceededException("Too many attempts"))

        assertFailsWith<OtpVerifyRateLimitExceededException> {
            authService.verify(VerifyParams(REQUEST_ID, CODE))
        }

        verifyNoInteractions(userService, tokenGenerator)
        verify(authDal, never()).createSession(any(), any(), any())
    }

    @Test
    fun `rejects attempts ttl shorter than code ttl`() {
        assertFailsWith<IllegalArgumentException> {
            AuthServiceImpl(
                authDal = authDal,
                mailService = mailService,
                userService = userService,
                tokenGenerator = tokenGenerator,
                hasher = hasher,
                codeTtl = codeTtl,
                retryAfter = retryAfter,
                rateWindow = rateWindow,
                maxSendsPerEmail = maxSendsPerEmail,
                maxSendsPerIp = maxSendsPerIp,
                sessionTtl = sessionTtl,
                attemptsTtl = codeTtl.minusSeconds(1),
                maxAttempts = maxAttempts,
            )
        }
    }

    private fun stubGeneratedCode() {
        whenever(tokenGenerator.generateOtp()).thenReturn(CODE)
        whenever(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
    }

    private fun stubVerifySuccess() {
        whenever(hasher.hmacHash(CODE)).thenReturn(CODE_HASH)
        whenever(hasher.hmacHash(TOKEN)).thenReturn(TOKEN_HASH)
        whenever(authDal.consumeOtp(REQUEST_ID, CODE_HASH, attemptsTtl, maxAttempts)).thenReturn(EMAIL)
        whenever(userService.findOrCreateByEmail(EMAIL)).thenReturn(User(USER_ID, EMAIL, UserRole.USER, 1))
        whenever(tokenGenerator.generateOpaque()).thenReturn(TOKEN)
    }

    private fun captureRequestIdFromOtpCreation(): UUID {
        val requestId = argumentCaptor<UUID>()
        verify(authDal).createOrReplaceOtp(
            requestId.capture(),
            eq(EMAIL),
            eq(CODE_HASH),
            eq(codeTtl),
        )

        return requestId.firstValue
    }

    private companion object {
        const val EMAIL = "user@example.com"
        const val IP = "203.0.113.7"
        const val CODE = "123456"
        const val CODE_HASH = "hashed-code"
        const val TOKEN = "opaque-token"
        const val TOKEN_HASH = "hashed-token"
        const val USER_ID = 7

        val REQUEST_ID: UUID = UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6")
    }
}
