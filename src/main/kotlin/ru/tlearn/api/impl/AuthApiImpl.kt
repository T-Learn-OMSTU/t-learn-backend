package ru.tlearn.api.impl

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import ru.tlearn.api.AuthApi
import ru.tlearn.api.mapper.AuthMapper.mapSendRequestToService
import ru.tlearn.api.mapper.AuthMapper.mapSendServiceToResponse
import ru.tlearn.api.mapper.AuthMapper.mapVerifyRequestToService
import ru.tlearn.api.mapper.AuthMapper.mapVerifyServiceToResponse
import ru.tlearn.api.model.SendOtpRequest
import ru.tlearn.api.model.SendOtpResponse
import ru.tlearn.api.model.VerifyRequest
import ru.tlearn.api.model.VerifyResponse
import ru.tlearn.service.AuthService

@RestController
class AuthApiImpl(
    private val authService: AuthService,
    private val httpRequest: HttpServletRequest,
) : AuthApi {
    override fun sendOtp(sendOtpRequest: SendOtpRequest): ResponseEntity<SendOtpResponse> {
        val result = authService.sendOtp(mapSendRequestToService(sendOtpRequest), httpRequest.remoteAddr)

        return ResponseEntity.ok(mapSendServiceToResponse(result))
    }

    override fun verifyOtp(verifyRequest: VerifyRequest): ResponseEntity<VerifyResponse> {
        val result = authService.verify(mapVerifyRequestToService(verifyRequest))

        return ResponseEntity
            .ok()
            .cacheControl(CacheControl.noStore())
            .body(mapVerifyServiceToResponse(result))
    }
}
