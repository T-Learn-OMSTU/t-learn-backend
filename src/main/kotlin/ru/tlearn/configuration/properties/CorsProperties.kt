package ru.tlearn.configuration.properties

data class CorsProperties(
    val allowedOrigins: List<String> = emptyList(),
)
