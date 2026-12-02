package ru.tlearn.service

import ru.tlearn.integration.mail.MailSender
import ru.tlearn.integration.mail.MailTemplateRenderer
import ru.tlearn.integration.mail.model.MailMessage
import ru.tlearn.service.impl.MailServiceImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MailServiceTest {
    private val mailSender = CapturingMailSender()
    private val templateRenderer = CapturingTemplateRenderer()
    private val service = MailServiceImpl(mailSender, templateRenderer)

    @Test
    fun `sends otp with formatted expiration`() {
        service.sendOtp("user@example.com", "123456", 5.minutes)

        assertEquals("mail/otp", templateRenderer.template)
        assertEquals("123456", templateRenderer.variables["code"])
        assertEquals("5 мин.", templateRenderer.variables["expirationTime"])
        assertEquals("user@example.com", mailSender.message?.to)
        assertEquals("Код подтверждения", mailSender.message?.subject)
        assertEquals("<html/>", mailSender.message?.body)
    }

    @Test
    fun `formats minutes and seconds`() {
        service.sendOtp("user@example.com", "123456", 1.minutes + 30.seconds)

        assertEquals("1 мин. 30 сек.", templateRenderer.variables["expirationTime"])
    }

    @Test
    fun `rejects non-positive expiration`() {
        assertFailsWith<IllegalArgumentException> {
            service.sendOtp("user@example.com", "123456", Duration.ZERO)
        }
    }

    private class CapturingMailSender : MailSender {
        var message: MailMessage? = null

        override fun send(message: MailMessage) {
            this.message = message
        }
    }

    private class CapturingTemplateRenderer : MailTemplateRenderer {
        var template: String? = null
        var variables: Map<String, Any> = emptyMap()

        override fun render(
            template: String,
            variables: Map<String, Any>,
        ): String {
            this.template = template
            this.variables = variables
            return "<html/>"
        }
    }
}
