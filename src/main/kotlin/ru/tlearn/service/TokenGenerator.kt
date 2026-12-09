package ru.tlearn.service

interface TokenGenerator {
    fun generateOtp(): String

    fun generateOpaque(): String
}
