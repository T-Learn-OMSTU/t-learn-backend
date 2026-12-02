package ru.tlearn.configuration.properties

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class PropertiesConfiguration {
    @Bean
    fun mailProperties(
        @Value("\${spring.mail.from}") from: String,
    ): MailProperties = MailProperties(from)
}
