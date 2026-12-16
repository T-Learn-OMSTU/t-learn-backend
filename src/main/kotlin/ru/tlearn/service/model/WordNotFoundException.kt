package ru.tlearn.service.model

class WordNotFoundException(
    wordId: Int,
) : RuntimeException("Word $wordId not found")
