package ru.tlearn.api.impl

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import ru.tlearn.api.AuthApi
import ru.tlearn.api.mapper.AuthMapper.mapRequestToService
import ru.tlearn.api.mapper.AuthMapper.mapServiceToResponse
import ru.tlearn.api.model.SendOtpRequest
import ru.tlearn.api.model.SendOtpResponse
import ru.tlearn.service.AuthService

@RestController
class AuthApiImpl(
    private val authService: AuthService,
    private val httpRequest: HttpServletRequest,
) : AuthApi {
    override fun sendOtp(sendOtpRequest: SendOtpRequest): ResponseEntity<SendOtpResponse> {
        val result = authService.sendOtp(mapRequestToService(sendOtpRequest), httpRequest.remoteAddr)

        return ResponseEntity.ok(mapServiceToResponse(result))
    }
}
