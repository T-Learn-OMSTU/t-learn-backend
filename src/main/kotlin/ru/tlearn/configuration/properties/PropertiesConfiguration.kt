package ru.tlearn.configuration.properties

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
class PropertiesConfiguration {
    @Bean
    fun mailProperties(
        @Value("\${spring.mail.from}") from: String,
    ): MailProperties = MailProperties(from)

    @Bean
    fun otpProperties(
        @Value("\${otp.secret}") secret: String,
        @Value("\${otp.code-ttl}") codeTtl: Duration,
        @Value("\${otp.retry-after}") retryAfter: Duration,
        @Value("\${otp.rate-window}") rateWindow: Duration,
        @Value("\${otp.max-sends-per-email}") maxSendsPerEmail: Int,
        @Value("\${otp.max-sends-per-ip}") maxSendsPerIp: Int,
        @Value("\${otp.token-ttl}") tokenTtl: Duration,
        @Value("\${otp.attempts-ttl}") attemptsTtl: Duration,
        @Value("\${otp.max-attempts}") maxAttempts: Int,
    ): OtpProperties =
        OtpProperties(
            secret = secret,
            codeTtl = codeTtl,
            retryAfter = retryAfter,
            rateWindow = rateWindow,
            maxSendsPerEmail = maxSendsPerEmail,
            maxSendsPerIp = maxSendsPerIp,
            tokenTtl = tokenTtl,
            attemptsTtl = attemptsTtl,
            maxAttempts = maxAttempts,
        )

    @Bean
    fun corsProperties(
        @Value("\${app.cors.allowed-origins:}")
        allowedOrigins: String,
    ): CorsProperties =
        CorsProperties(
            allowedOrigins =
                allowedOrigins
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
        )
}
