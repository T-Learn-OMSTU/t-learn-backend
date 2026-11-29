package ru.tlearn.mail.sender

import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Component
import ru.tlearn.mail.config.MailProperties
import ru.tlearn.mail.model.MailMessage

@Component
class JavaMailMailSender(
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
