package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.tlearn.dal.UserDal
import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.MailTemplateRenderer
import ru.tlearn.service.MailService
import ru.tlearn.service.UserService
import ru.tlearn.service.impl.MailServiceImpl
import ru.tlearn.service.impl.UserServiceImpl

@Configuration
class ServiceConfiguration {
    @Bean
    fun userService(userDal: UserDal): UserService = UserServiceImpl(userDal)

    @Bean
    fun mailService(
        mailSender: MailSender,
        templateRenderer: MailTemplateRenderer,
    ): MailService = MailServiceImpl(mailSender, templateRenderer)
}
