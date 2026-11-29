package ru.tlearn.mail.template

interface MailTemplateRenderer {
    fun render(
        template: String,
        variables: Map<String, Any>,
    ): String
}
