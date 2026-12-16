package ru.tlearn.dao.model

data class WordEntity(
    val id: Int,
    val word: String,
    val transcription: String,
    val translation: String,
    val type: String,
)
