package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.tlearn.dal.AuthDal
import ru.tlearn.dal.UserDal
import ru.tlearn.dal.VocabularyDal
import ru.tlearn.dal.impl.AuthDalImpl
import ru.tlearn.dal.impl.UserDalImpl
import ru.tlearn.dal.impl.VocabularyDalImpl
import ru.tlearn.dao.AuthDao
import ru.tlearn.dao.SessionStore
import ru.tlearn.dao.UserJooqDao
import ru.tlearn.dao.VocabularyDao

@Configuration
class DalConfiguration {
    @Bean
    fun userDal(userJooqDao: UserJooqDao): UserDal = UserDalImpl(userJooqDao)

    @Bean
    fun vocabularyDal(vocabularyDao: VocabularyDao): VocabularyDal = VocabularyDalImpl(vocabularyDao)

    @Bean
    fun authDal(
        authDao: AuthDao,
        sessionStore: SessionStore,
    ): AuthDal = AuthDalImpl(authDao, sessionStore)
}
