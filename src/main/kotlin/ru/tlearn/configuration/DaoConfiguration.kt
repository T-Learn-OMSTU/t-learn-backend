package ru.tlearn.configuration

import org.jooq.DSLContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.core.StringRedisTemplate
import ru.tlearn.dao.LearningDao
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.dao.VocabularyDao
import ru.tlearn.dao.impl.LearningJooqDaoImpl
import ru.tlearn.dao.impl.OtpRedisDaoImpl
import ru.tlearn.dao.impl.UserJooqDaoImpl
import ru.tlearn.dao.impl.VocabularyJooqDaoImpl

@Configuration
class DaoConfiguration {
    @Bean
    fun userJooqDao(dsl: DSLContext): UserJooqDao = UserJooqDaoImpl(dsl)

    @Bean
    fun vocabularyJooqDao(dsl: DSLContext): VocabularyDao = VocabularyJooqDaoImpl(dsl)

    @Bean
    fun learningJooqDao(dsl: DSLContext): LearningDao = LearningJooqDaoImpl(dsl)

    @Bean
    fun otpRedisDao(redis: StringRedisTemplate): OtpRedisDaoImpl = OtpRedisDaoImpl(redis)
}
