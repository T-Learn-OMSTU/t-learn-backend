package ru.tlearn.mail.model

data class MailMessage(
    val to: String,
    val subject: String,
    val body: String,
)
