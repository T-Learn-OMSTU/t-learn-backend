package ru.tlearn.configuration

import org.jooq.DSLContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.core.StringRedisTemplate
import ru.tlearn.dao.AuthDao
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.dao.impl.OtpRedisDaoImpl
import ru.tlearn.dao.impl.UserJooqDaoImpl

@Configuration
class DaoConfiguration {
    @Bean
    fun userJooqDao(dsl: DSLContext): UserJooqDao = UserJooqDaoImpl(dsl)

    @Bean
    fun authDao(redis: StringRedisTemplate): AuthDao = OtpRedisDaoImpl(redis)
}
