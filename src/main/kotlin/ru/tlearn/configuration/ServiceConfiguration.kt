package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.tlearn.configuration.properties.OtpProperties
import ru.tlearn.dal.AuthDal
import ru.tlearn.dal.LearningDal
import ru.tlearn.dal.UserDal
import ru.tlearn.dal.VocabularyDal
import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.MailTemplateRenderer
import ru.tlearn.service.AuthService
import ru.tlearn.service.Hasher
import ru.tlearn.service.LearningService
import ru.tlearn.service.MailService
import ru.tlearn.service.TokenGenerator
import ru.tlearn.service.UserLearningService
import ru.tlearn.service.UserService
import ru.tlearn.service.VocabularyLearningService
import ru.tlearn.service.impl.AuthServiceImpl
import ru.tlearn.service.impl.HmacHasherImpl
import ru.tlearn.service.impl.LearningServiceImpl
import ru.tlearn.service.impl.MailServiceImpl
import ru.tlearn.service.impl.TokenGeneratorImpl
import ru.tlearn.service.impl.UserServiceImpl
import ru.tlearn.service.impl.VocabularyServiceImpl
import java.time.Clock

@Configuration
class ServiceConfiguration {
    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun userService(userDal: UserDal): UserService = UserServiceImpl(userDal)

    @Bean
    fun userLearningService(userDal: UserDal): UserLearningService = UserServiceImpl(userDal)

    @Bean
    fun vocabularyLearningService(vocabularyDal: VocabularyDal): VocabularyLearningService = VocabularyServiceImpl(vocabularyDal)

    @Bean
    fun learningService(
        vocabularyLearningService: VocabularyLearningService,
        userLearningService: UserLearningService,
        learningDal: LearningDal,
        clock: Clock,
    ): LearningService =
        LearningServiceImpl(
            vocabularyLearningService = vocabularyLearningService,
            userLearningService = userLearningService,
            learningDal = learningDal,
            clock = clock,
        )

    @Bean
    fun mailService(
        mailSender: MailSender,
        templateRenderer: MailTemplateRenderer,
    ): MailService = MailServiceImpl(mailSender, templateRenderer)

    @Bean
    fun tokenGenerator(): TokenGenerator = TokenGeneratorImpl()

    @Bean
    fun hasher(otpProperties: OtpProperties): Hasher = HmacHasherImpl(otpProperties.secret)

    @Bean
    fun authService(
        authDal: AuthDal,
        mailService: MailService,
        userService: UserService,
        tokenGenerator: TokenGenerator,
        hasher: Hasher,
        otpProperties: OtpProperties,
    ): AuthService =
        AuthServiceImpl(
            authDal = authDal,
            mailService = mailService,
            userService = userService,
            tokenGenerator = tokenGenerator,
            hasher = hasher,
            codeTtl = otpProperties.codeTtl,
            retryAfter = otpProperties.retryAfter,
            rateWindow = otpProperties.rateWindow,
            maxSendsPerEmail = otpProperties.maxSendsPerEmail,
            maxSendsPerIp = otpProperties.maxSendsPerIp,
            sessionTtl = otpProperties.tokenTtl,
            attemptsTtl = otpProperties.attemptsTtl,
            maxAttempts = otpProperties.maxAttempts,
        )
}
