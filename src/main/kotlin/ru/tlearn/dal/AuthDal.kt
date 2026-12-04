package ru.tlearn.dal

import java.util.UUID

interface AuthDal {
    fun saveOtp(requestId: UUID, email: String, hash: String, codeTtl: java.time.Duration)
    fun sendOtp(email: String, code: String)
}