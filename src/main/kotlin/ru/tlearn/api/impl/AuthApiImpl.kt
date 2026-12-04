package ru.tlearn.api.impl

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
    private val authService: AuthService
) : AuthApi {
   /*
    override fun logout(): ResponseEntity<Unit> {
        authService.logout()

        return ResponseEntity.noContent().build()
    }
    */

    override fun sendOtp(sendOtpRequest: SendOtpRequest): ResponseEntity<SendOtpResponse> {
        val result = authService.sendOtp(mapRequestToService(sendOtpRequest))

        return ResponseEntity.ok(mapServiceToResponse(result))
    }
}