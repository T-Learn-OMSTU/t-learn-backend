package ru.tlearn.configuration

import org.jooq.DSLContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.dao.impl.UserJooqDaoImpl

@Configuration
class DaoConfiguration {
    @Bean
    fun userJooqDao(dsl: DSLContext): UserJooqDao = UserJooqDaoImpl(dsl)
}
