package ru.tlearn.dao.model

enum class OtpSendPermitStatus {
    ALLOWED,
    RETRY_AFTER,
    EMAIL_RATE_LIMIT_EXCEEDED,
    IP_RATE_LIMIT_EXCEEDED,
}
