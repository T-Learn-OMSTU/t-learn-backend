package ru.tlearn.api.filter

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.http.HttpHeaders
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetails
import ru.tlearn.service.AuthService
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TokenAuthFilterTest {
    private val authService = mock<AuthService>()
    private val filter = TokenAuthFilter(authService)

    @BeforeEach
    fun setUp() {
        SecurityContextHolder.clearContext()
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `passes request through without authorization header`() {
        val chain = performRequest()

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verifyNoInteractions(authService)
    }

    @Test
    fun `ignores non bearer authorization scheme`() {
        val chain = performRequest("Basic dXNlcjpwYXNz")

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verifyNoInteractions(authService)
    }

    @Test
    fun `accepts bearer scheme case insensitively`() {
        whenever(authService.resolveUserId(TOKEN)).thenReturn(USER_ID)

        listOf("Bearer", "bearer", "BEARER").forEach { scheme ->
            SecurityContextHolder.clearContext()

            val chain = performRequest("$scheme $TOKEN")

            assertEquals(USER_ID, SecurityContextHolder.getContext().authentication?.principal, "scheme: $scheme")
            assertNotNull(chain.request)
        }
    }

    @Test
    fun `trims whitespace around token`() {
        whenever(authService.resolveUserId(TOKEN)).thenReturn(USER_ID)

        performRequest("Bearer   $TOKEN   ")

        verify(authService).resolveUserId(TOKEN)
        assertEquals(USER_ID, SecurityContextHolder.getContext().authentication?.principal)
    }

    @Test
    fun `does not authenticate when token is missing or blank`() {
        listOf("Bearer", "Bearer ", "Bearer      ").forEach { header ->
            SecurityContextHolder.clearContext()

            val chain = performRequest(header)

            assertNull(SecurityContextHolder.getContext().authentication, "header: $header")
            assertNotNull(chain.request)
        }

        verifyNoInteractions(authService)
    }

    @Test
    fun `authenticates request when token resolves to user id`() {
        whenever(authService.resolveUserId(TOKEN)).thenReturn(USER_ID)

        val chain = performRequest("Bearer $TOKEN")

        val authentication = assertNotNull(SecurityContextHolder.getContext().authentication)
        assertEquals(USER_ID, authentication.principal)
        assertNull(authentication.credentials)
        assertTrue(authentication.authorities.isEmpty())
        assertTrue(authentication.isAuthenticated)
        assertEquals(REMOTE_ADDR, (authentication.details as WebAuthenticationDetails).remoteAddress)
        assertNotNull(chain.request)
        verify(authService).resolveUserId(TOKEN)
    }

    @Test
    fun `does not authenticate when token is unknown`() {
        whenever(authService.resolveUserId(UNKNOWN_TOKEN)).thenReturn(null)

        val chain = performRequest("Bearer $UNKNOWN_TOKEN")

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verify(authService).resolveUserId(UNKNOWN_TOKEN)
    }

    @Test
    fun `does not authenticate when resolved user id is blank`() {
        whenever(authService.resolveUserId(TOKEN)).thenReturn("   ")

        val chain = performRequest("Bearer $TOKEN")

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verify(authService).resolveUserId(TOKEN)
    }

    @Test
    fun `keeps existing authentication and does not resolve token`() {
        val existingAuthentication = UsernamePasswordAuthenticationToken("existing-user", null, emptyList())
        SecurityContextHolder.setContext(
            SecurityContextHolder.createEmptyContext().apply {
                authentication = existingAuthentication
            },
        )

        val chain = performRequest("Bearer $TOKEN")

        assertSame(existingAuthentication, SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verifyNoInteractions(authService)
    }

    @Test
    fun `continues filter chain without authentication when token resolution fails`() {
        whenever(authService.resolveUserId(TOKEN)).thenThrow(IllegalStateException("redis is down"))

        val chain = performRequest("Bearer $TOKEN")

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        verify(authService).resolveUserId(TOKEN)
    }

    private fun performRequest(authorization: String? = null): MockFilterChain {
        val request =
            MockHttpServletRequest("GET", "/api/v1/vocabularies").apply {
                remoteAddr = REMOTE_ADDR
                if (authorization != null) {
                    addHeader(HttpHeaders.AUTHORIZATION, authorization)
                }
            }
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        return chain
    }

    private companion object {
        const val TOKEN = "opaque-token"
        const val UNKNOWN_TOKEN = "unknown-token"
        const val USER_ID = "7"
        const val REMOTE_ADDR = "203.0.113.7"
    }
}
