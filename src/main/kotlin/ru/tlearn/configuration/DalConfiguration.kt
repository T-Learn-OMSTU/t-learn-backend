package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.tlearn.dal.UserDal
import ru.tlearn.dal.impl.UserDalImpl
import ru.tlearn.dao.UserJooqDao

@Configuration
class DalConfiguration {
    @Bean
    fun userDal(userJooqDao: UserJooqDao): UserDal = UserDalImpl(userJooqDao)
}
