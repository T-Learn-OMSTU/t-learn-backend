package ru.tlearn.configuration.properties

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import kotlin.time.Duration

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
    ) : OtpProperties = OtpProperties(secret, codeTtl, retryAfter)
}
