package ru.tlearn.configuration

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import ru.tlearn.api.filter.TokenAuthFilter
import ru.tlearn.api.handler.JsonAccessDeniedHandler
import ru.tlearn.api.handler.JsonAuthenticationEntryPoint
import ru.tlearn.configuration.properties.CorsProperties
import ru.tlearn.service.AuthService
import tools.jackson.databind.ObjectMapper

@Configuration
class SecurityConfiguration {
    @Bean
    fun jsonAuthenticationEntryPoint(objectMapper: ObjectMapper): JsonAuthenticationEntryPoint = JsonAuthenticationEntryPoint(objectMapper)

    @Bean
    fun jsonAccessDeniedHandler(objectMapper: ObjectMapper): JsonAccessDeniedHandler = JsonAccessDeniedHandler(objectMapper)

    @Bean
    fun corsConfigurationSource(corsProperties: CorsProperties): CorsConfigurationSource {
        val configuration =
            CorsConfiguration().apply {
                allowedOrigins = corsProperties.allowedOrigins

                allowedMethods =
                    listOf(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS",
                    )

                allowedHeaders =
                    listOf(
                        HttpHeaders.AUTHORIZATION,
                        HttpHeaders.CONTENT_TYPE,
                    )

                allowCredentials = false
                maxAge = 3600L
            }

        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", configuration)
        }
    }

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        authService: AuthService,
        authenticationEntryPoint: JsonAuthenticationEntryPoint,
        accessDeniedHandler: JsonAccessDeniedHandler,
        corsConfigurationSource: CorsConfigurationSource,
    ): SecurityFilterChain {
        // создается не как отдельный бин, чтобы спринрг не зарегал фильтр как сервлет фильтр (под вопросом пока)
        val tokenAuthFilter = TokenAuthFilter(authService)

        return http
            .cors {
                it.configurationSource(corsConfigurationSource)
            }.csrf { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }.exceptionHandling {
                it.authenticationEntryPoint(authenticationEntryPoint)
                it.accessDeniedHandler(accessDeniedHandler)
            }.authorizeHttpRequests {
                it
                    .requestMatchers(
                        "/api/v1/auth/send",
                        "/api/v1/auth/verify",
                        "/error",
                    ).permitAll()
                    .anyRequest()
                    .authenticated()
            }.addFilterBefore(
                tokenAuthFilter,
                UsernamePasswordAuthenticationFilter::class.java,
            ).build()
    }
}
