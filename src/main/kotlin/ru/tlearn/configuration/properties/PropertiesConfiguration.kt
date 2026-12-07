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
    ): OtpProperties = OtpProperties(secret, codeTtl, retryAfter, rateWindow, maxSendsPerEmail, maxSendsPerIp)
}
