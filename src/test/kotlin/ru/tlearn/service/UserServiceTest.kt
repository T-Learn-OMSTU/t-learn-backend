package ru.tlearn.service

import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import ru.tlearn.dal.UserDal
import ru.tlearn.service.impl.UserServiceImpl
import ru.tlearn.service.model.User
import ru.tlearn.service.model.UserRole
import kotlin.test.assertEquals

class UserServiceTest {
    private val userDal = mock(UserDal::class.java)
    private val userService = UserServiceImpl(userDal)

    @Test
    fun `returns user created by dal`() {
        val user = User(id = 1, email = "user@example.com", role = UserRole.USER, vocab = 1)
        `when`(userDal.findOrCreateByEmail("user@example.com")).thenReturn(user)

        val result = userService.findOrCreateByEmail("user@example.com")

        assertEquals(user, result)
    }

    @Test
    fun `normalizes email before find or create`() {
        val user = User(id = 1, email = "user@example.com", role = UserRole.USER, vocab = 1)
        `when`(userDal.findOrCreateByEmail("user@example.com")).thenReturn(user)

        userService.findOrCreateByEmail("  User@Example.COM  ")

        verify(userDal).findOrCreateByEmail("user@example.com")
    }
}
