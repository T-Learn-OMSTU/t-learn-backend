package ru.tlearn.mail.sender

import ru.tlearn.mail.model.MailMessage

interface MailSender {
    fun send(message: MailMessage)
}
