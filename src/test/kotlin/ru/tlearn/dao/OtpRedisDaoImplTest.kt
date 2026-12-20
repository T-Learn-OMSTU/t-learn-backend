package ru.tlearn.dao

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import ru.tlearn.dao.impl.OtpRedisDaoImpl
import ru.tlearn.dao.model.OtpConsumeResult
import ru.tlearn.dao.model.OtpEntity
import ru.tlearn.dao.model.OtpSendPermitStatus
import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Testcontainers
class OtpRedisDaoImplTest {
    @BeforeEach
    fun setUp() {
        connectionFactory =
            LettuceConnectionFactory(
                RedisStandaloneConfiguration(redis.host, redis.getMappedPort(REDIS_PORT)),
            ).apply { afterPropertiesSet() }
        redisTemplate = StringRedisTemplate(connectionFactory).apply { afterPropertiesSet() }
        redisTemplate.connectionFactory!!.connection.use { it.serverCommands().flushAll() }
        dao = OtpRedisDaoImpl(redisTemplate)
    }

    @AfterEach
    fun tearDown() {
        connectionFactory.destroy()
    }

    @Test
    fun `send permit stores retry marker and blocks repeated request`() {
        val email = "user@example.com"
        val ip = "203.0.113.7"
        val requestId = UUID.randomUUID()

        val first =
            dao.acquireSendPermit(
                requestId = requestId,
                email = email,
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 5,
                maxSendsPerIp = 5,
            )

        assertEquals(OtpSendPermitStatus.ALLOWED, first)
        assertEquals(requestId.toString(), redisTemplate.opsForValue().get(OtpKeys.retryKey(email)))
        assertEquals("1", redisTemplate.opsForValue().get(OtpKeys.emailRateKey(email)))
        assertEquals("1", redisTemplate.opsForValue().get(OtpKeys.ipRateKey(ip)))

        val second =
            dao.acquireSendPermit(
                requestId = UUID.randomUUID(),
                email = email,
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 5,
                maxSendsPerIp = 5,
            )

        assertEquals(OtpSendPermitStatus.RETRY_AFTER, second)
    }

    @Test
    fun `send permit enforces email limit`() {
        val email = "user@example.com"
        val ip = "203.0.113.7"

        repeat(2) {
            val status =
                dao.acquireSendPermit(
                    requestId = UUID.randomUUID(),
                    email = email,
                    ip = ip,
                    retryAfter = Duration.ofSeconds(60),
                    rateWindow = Duration.ofMinutes(1),
                    maxSendsPerEmail = 2,
                    maxSendsPerIp = 10,
                )
            assertEquals(OtpSendPermitStatus.ALLOWED, status)
            redisTemplate.delete(OtpKeys.retryKey(email))
        }

        val status =
            dao.acquireSendPermit(
                requestId = UUID.randomUUID(),
                email = email,
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 2,
                maxSendsPerIp = 10,
            )

        assertEquals(OtpSendPermitStatus.EMAIL_RATE_LIMIT_EXCEEDED, status)
    }

    @Test
    fun `send permit enforces ip limit across emails`() {
        val ip = "203.0.113.7"

        val first =
            dao.acquireSendPermit(
                requestId = UUID.randomUUID(),
                email = "first@example.com",
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 10,
                maxSendsPerIp = 2,
            )
        val second =
            dao.acquireSendPermit(
                requestId = UUID.randomUUID(),
                email = "second@example.com",
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 10,
                maxSendsPerIp = 2,
            )
        val third =
            dao.acquireSendPermit(
                requestId = UUID.randomUUID(),
                email = "third@example.com",
                ip = ip,
                retryAfter = Duration.ofSeconds(60),
                rateWindow = Duration.ofMinutes(1),
                maxSendsPerEmail = 10,
                maxSendsPerIp = 2,
            )

        assertEquals(OtpSendPermitStatus.ALLOWED, first)
        assertEquals(OtpSendPermitStatus.ALLOWED, second)
        assertEquals(OtpSendPermitStatus.IP_RATE_LIMIT_EXCEEDED, third)
    }

    @Test
    fun `create or replace stores otp and removes previous request keys`() {
        val email = "user@example.com"
        val first = OtpEntity(UUID.randomUUID(), email, "hash-one")
        val second = OtpEntity(UUID.randomUUID(), email, "hash-two")

        dao.createOrReplaceOtp(first, Duration.ofMinutes(5))
        redisTemplate.opsForValue().set(OtpKeys.attemptsKey(first.requestId), "1")

        assertEquals(first, dao.findByRequestId(first.requestId))
        assertEquals(first.requestId.toString(), redisTemplate.opsForValue().get(OtpKeys.currentKey(email)))
        assertTrue(ttlMillis(OtpKeys.requestKey(first.requestId)) in 1..Duration.ofMinutes(5).toMillis())

        dao.createOrReplaceOtp(second, Duration.ofMinutes(5))

        assertNull(dao.findByRequestId(first.requestId))
        assertFalse(redisTemplate.hasKey(OtpKeys.attemptsKey(first.requestId)))
        assertEquals(second, dao.findByRequestId(second.requestId))
        assertEquals(second.requestId.toString(), redisTemplate.opsForValue().get(OtpKeys.currentKey(email)))
    }

    @Test
    fun `consume otp counts invalid attempts and burns otp on success`() {
        val entity = OtpEntity(UUID.randomUUID(), "user@example.com", "correct-hash")
        dao.createOrReplaceOtp(entity, Duration.ofMinutes(5))

        val invalid = dao.consumeOtp(entity.requestId, "wrong-hash", Duration.ofMinutes(10), maxAttempts = 3)

        assertEquals(OtpConsumeResult.Invalid, invalid)
        assertEquals("1", redisTemplate.opsForValue().get(OtpKeys.attemptsKey(entity.requestId)))
        assertTrue(ttlMillis(OtpKeys.attemptsKey(entity.requestId)) in 1..Duration.ofMinutes(10).toMillis())

        val success = dao.consumeOtp(entity.requestId, entity.codeHash, Duration.ofMinutes(10), maxAttempts = 3)

        assertIs<OtpConsumeResult.Success>(success)
        assertEquals(entity.email, success.email)
        assertFalse(redisTemplate.hasKey(OtpKeys.requestKey(entity.requestId)))
        assertFalse(redisTemplate.hasKey(OtpKeys.attemptsKey(entity.requestId)))
        assertFalse(redisTemplate.hasKey(OtpKeys.currentKey(entity.email)))
    }

    @Test
    fun `consume otp rejects when attempts limit reached`() {
        val entity = OtpEntity(UUID.randomUUID(), "user@example.com", "correct-hash")
        dao.createOrReplaceOtp(entity, Duration.ofMinutes(5))
        redisTemplate.opsForValue().set(OtpKeys.attemptsKey(entity.requestId), "3", Duration.ofMinutes(10))

        val result = dao.consumeOtp(entity.requestId, entity.codeHash, Duration.ofMinutes(10), maxAttempts = 3)

        assertEquals(OtpConsumeResult.TooManyAttempts, result)
        assertEquals(entity, dao.findByRequestId(entity.requestId))
    }

    @Test
    fun `consume otp returns expired for unknown request`() {
        val result =
            dao.consumeOtp(
                requestId = UUID.randomUUID(),
                codeHash = "any-hash",
                attemptsTtl = Duration.ofMinutes(10),
                maxAttempts = 3,
            )

        assertEquals(OtpConsumeResult.Expired, result)
    }

    @Test
    fun `creates session with user id and ttl`() {
        val tokenHash = "hashed-token"

        dao.createSession(userId = 42, tokenHash = tokenHash, sessionTtl = Duration.ofMinutes(5))

        assertEquals("42", redisTemplate.opsForValue().get(OtpKeys.sessionKey(tokenHash)))
        assertTrue(ttlMillis(OtpKeys.sessionKey(tokenHash)) in 1..Duration.ofMinutes(5).toMillis())
        assertEquals(42, dao.findByTokenHash(tokenHash))
    }

    @Test
    fun `returns null when stored session user id is not numeric`() {
        val tokenHash = "hashed-token"
        redisTemplate.opsForValue().set(OtpKeys.sessionKey(tokenHash), "corrupted")

        assertNull(dao.findByTokenHash(tokenHash))
    }

    private fun ttlMillis(key: String): Long = redisTemplate.getExpire(key, TimeUnit.MILLISECONDS)

    companion object {
        private const val REDIS_PORT = 6379

        @Container
        @JvmStatic
        val redis: GenericContainer<*> =
            GenericContainer(DockerImageName.parse("redis:7-alpine"))
                .withExposedPorts(REDIS_PORT)
    }

    private lateinit var connectionFactory: LettuceConnectionFactory
    private lateinit var redisTemplate: StringRedisTemplate
    private lateinit var dao: OtpRedisDaoImpl
}
