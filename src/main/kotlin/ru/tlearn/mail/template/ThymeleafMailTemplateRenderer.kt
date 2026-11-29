package ru.tlearn.mail.template

import org.springframework.stereotype.Component
import org.thymeleaf.context.Context
import org.thymeleaf.spring6.SpringTemplateEngine

@Component
class ThymeleafMailTemplateRenderer(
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
