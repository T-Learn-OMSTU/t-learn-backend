package ru.tlearn.api.mapper

import ru.tlearn.api.model.SendOtpRequest
import ru.tlearn.api.model.SendOtpResponse
import ru.tlearn.api.model.VerifyRequest
import ru.tlearn.api.model.VerifyResponse
import ru.tlearn.service.model.SendOtpResult
import ru.tlearn.service.model.VerifyParams
import ru.tlearn.service.model.VerifyResult

object AuthMapper {
    fun mapSendRequestToService(sendOtpRequest: SendOtpRequest): String = sendOtpRequest.email

    fun mapSendServiceToResponse(sendOtpResult: SendOtpResult): SendOtpResponse =
        SendOtpResponse(
            requestId = sendOtpResult.requestId,
            expiresIn = sendOtpResult.expiresIn,
            retryAfter = sendOtpResult.retryAfter,
        )

    fun mapVerifyRequestToService(verifyOtpRequest: VerifyRequest): VerifyParams =
        VerifyParams(
            requestId = verifyOtpRequest.requestId,
            code = verifyOtpRequest.code
        )

    fun mapVerifyServiceToResponse(verifyResult: VerifyResult): VerifyResponse =
        VerifyResponse(
            accessToken = verifyResult.accessToken,
            expiresIn = verifyResult.expiresIn,
            tokenType = mapStringToTokenType(verifyResult.tokenType)
        )

    fun mapStringToTokenType(tokenType: String): VerifyResponse.TokenType =
        VerifyResponse.TokenType.valueOf(tokenType)
}
