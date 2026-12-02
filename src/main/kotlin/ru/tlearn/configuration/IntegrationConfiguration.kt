package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.mail.javamail.JavaMailSender
import org.thymeleaf.spring6.SpringTemplateEngine
import ru.tlearn.configuration.properties.MailProperties
import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.MailTemplateRenderer
import ru.tlearn.integration.mail.impl.MailSenderImpl
import ru.tlearn.integration.mail.impl.MailTemplateRendererImpl

@Configuration
class IntegrationConfiguration {
    @Bean
    fun smtpMailSender(
        javaMailSender: JavaMailSender,
        mailProperties: MailProperties,
    ): MailSender = MailSenderImpl(javaMailSender, mailProperties)

    @Bean
    fun mailTemplateRenderer(templateEngine: SpringTemplateEngine): MailTemplateRenderer = MailTemplateRendererImpl(templateEngine)
}
