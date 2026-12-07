package ru.tlearn.api.mapper

import ru.tlearn.api.model.SendOtpRequest
import ru.tlearn.api.model.SendOtpResponse
import ru.tlearn.service.model.SendOtpResult

object AuthMapper {
    fun mapRequestToService(sendOtpRequest: SendOtpRequest): String = sendOtpRequest.email

    fun mapServiceToResponse(sendOtpResult: SendOtpResult): SendOtpResponse =
        SendOtpResponse(
            requestId = sendOtpResult.requestId,
            expiresIn = sendOtpResult.expiresIn,
            retryAfter = sendOtpResult.retryAfter,
        )
}
