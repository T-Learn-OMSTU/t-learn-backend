package ru.tlearn.integration.mail

import ru.tlearn.integration.mail.model.MailMessage

interface MailSender {
    fun send(message: MailMessage)
}
