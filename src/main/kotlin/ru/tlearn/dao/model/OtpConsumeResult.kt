package ru.tlearn.dao.model

sealed interface OtpConsumeResult {
    data class Success(
        val email: String,
    ) : OtpConsumeResult

    data object Invalid : OtpConsumeResult

    data object Expired : OtpConsumeResult

    data object TooManyAttempts : OtpConsumeResult
}
