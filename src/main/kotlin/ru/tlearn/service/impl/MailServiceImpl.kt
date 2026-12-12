package ru.tlearn.service.impl

import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.MailTemplateRenderer
import ru.tlearn.integration.mail.model.MailMessage
import ru.tlearn.service.MailService
import java.time.Duration

class MailServiceImpl(
    private val mailSender: MailSender,
    private val templateRenderer: MailTemplateRenderer,
) : MailService {
    override fun sendOtp(
        email: String,
        code: String,
        expirationTime: Duration,
    ) {
        require(!expirationTime.isNegative && !expirationTime.isZero) { "expirationTime must be positive" }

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
        val totalSeconds = duration.seconds
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return buildList {
            if (minutes > 0) add("$minutes мин.")
            if (seconds > 0) add("$seconds сек.")
        }.joinToString(" ")
    }
}
