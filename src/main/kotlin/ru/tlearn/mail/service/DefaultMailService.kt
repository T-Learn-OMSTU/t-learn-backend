package ru.tlearn.mail.service

import org.springframework.stereotype.Service
import ru.tlearn.mail.model.MailMessage
import ru.tlearn.mail.sender.MailSender
import ru.tlearn.mail.template.MailTemplateRenderer
import kotlin.time.Duration

@Service
class DefaultMailService(
    private val mailSender: MailSender,
    private val templateRenderer: MailTemplateRenderer,
) : MailService {
    override fun sendOtp(
        email: String,
        code: String,
        expirationTime: Duration,
    ) {
        require(expirationTime > Duration.ZERO) { "expirationTime must be positive" }

        val html =
            templateRenderer.render(
                template = "mail/otp",
                variables =
                    mapOf(
                        "code" to code,
                        "expirationTime" to formatDuration(expirationTime),
                    ),
            )

        mailSender.send(
            MailMessage(
                to = email,
                subject = "Код подтверждения",
                body = html,
            ),
        )
    }

    private fun formatDuration(duration: Duration): String {
        val totalSeconds = duration.inWholeSeconds
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return buildList {
            if (minutes > 0) add("$minutes мин.")
            if (seconds > 0) add("$seconds сек.")
        }.joinToString(" ")
    }
}
