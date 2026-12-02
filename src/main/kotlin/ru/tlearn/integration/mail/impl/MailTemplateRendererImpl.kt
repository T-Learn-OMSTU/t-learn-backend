package ru.tlearn.integration.mail.impl

import org.thymeleaf.context.Context
import org.thymeleaf.spring6.SpringTemplateEngine
import ru.tlearn.integration.mail.MailTemplateRenderer

class MailTemplateRendererImpl(
    private val templateEngine: SpringTemplateEngine,
) : MailTemplateRenderer {
    override fun render(
        template: String,
        variables: Map<String, Any>,
    ): String {
        val context =
            Context().apply {
                setVariables(variables)
            }

        return templateEngine.process(template, context)
    }
}
