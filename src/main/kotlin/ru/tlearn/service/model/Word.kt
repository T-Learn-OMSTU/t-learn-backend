package ru.tlearn.service.model

data class Word(
    val id: Int,
    val word: String,
    val transcription: String,
    val translation: String,
    val type: WordType,
)
