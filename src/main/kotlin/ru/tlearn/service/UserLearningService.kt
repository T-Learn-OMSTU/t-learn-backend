package ru.tlearn.service

interface UserLearningService {
    fun getSelectedVocabulary(userId: Int): Int
}
