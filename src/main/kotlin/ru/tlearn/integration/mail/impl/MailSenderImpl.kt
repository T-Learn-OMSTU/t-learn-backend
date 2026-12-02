package ru.tlearn.integration.mail.impl

import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import ru.tlearn.configuration.properties.MailProperties
import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.model.MailMessage

class MailSenderImpl(
    private val javaMailSender: JavaMailSender,
    private val mailProperties: MailProperties,
) : MailSender {
    override fun send(message: MailMessage) {
        val mimeMessage = javaMailSender.createMimeMessage()

        val helper =
            MimeMessageHelper(
                mimeMessage,
                true,
                "UTF-8",
            ).apply {
                setFrom(mailProperties.from)
                setTo(message.to)
                setSubject(message.subject)
                setText(message.body, true)
            }

        javaMailSender.send(mimeMessage)
    }
}
