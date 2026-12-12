package ru.tlearn.api.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource
import org.springframework.web.filter.OncePerRequestFilter
import ru.tlearn.service.AuthService

class TokenAuthFilter(
    private val authService: AuthService,
) : OncePerRequestFilter() {
    private companion object {
        private val log = LoggerFactory.getLogger(TokenAuthFilter::class.java)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        if (SecurityContextHolder.getContext().authentication == null) {
            val rawToken = extractBearerToken(request)

            if (rawToken != null) {
                try {
                    val userId = authService.resolveUserId(rawToken)?.takeIf { it.isNotBlank() }

                    if (userId != null) {
                        val authentication =
                            UsernamePasswordAuthenticationToken(
                                userId,
                                null,
                                emptyList(),
                            ).apply {
                                details = WebAuthenticationDetailsSource().buildDetails(request)
                            }

                        val context = SecurityContextHolder.createEmptyContext()
                        context.authentication = authentication
                        SecurityContextHolder.setContext(context)
                    }
                } catch (ex: Exception) {
                    log.warn("Failed to resolve bearer token for {} {}", request.method, request.requestURI, ex)
                }
            }
        }
        filterChain.doFilter(request, response)
    }

    private fun extractBearerToken(request: HttpServletRequest): String? {
        val authorization = request.getHeader(HttpHeaders.AUTHORIZATION) ?: return null

        val prefix = "Bearer "

        if (!authorization.startsWith(prefix, ignoreCase = true)) {
            return null
        }

        return authorization
            .substring(prefix.length)
            .trim()
            .takeIf { it.isNotEmpty() }
    }
}
