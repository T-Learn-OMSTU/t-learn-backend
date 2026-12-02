package ru.tlearn.integration.mail.model

data class MailMessage(
    val to: String,
    val subject: String,
    val body: String,
)
