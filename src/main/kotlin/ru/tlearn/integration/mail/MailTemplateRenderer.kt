package ru.tlearn.integration.mail

interface MailTemplateRenderer {
    fun render(
        template: String,
        variables: Map<String, Any>,
    ): String
}
