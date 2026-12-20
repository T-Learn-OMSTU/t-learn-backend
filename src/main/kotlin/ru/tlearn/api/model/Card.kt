package ru.tlearn.api.model

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.fasterxml.jackson.annotation.JsonValue

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "cardType", visible = true)
@JsonSubTypes(
    JsonSubTypes.Type(value = NewCard::class, name = "NEW"),
    JsonSubTypes.Type(value = RotationCard::class, name = "ROTATION"),
)
interface Card {
    val cardType: CardType

    val direction: Direction

    val word: Word

    enum class CardType(
        @get:JsonValue val value: String,
    ) {
        NEW("NEW"),
        ROTATION("ROTATION"),
    }

    enum class Direction(
        @get:JsonValue val value: String,
    ) {
        EN_RU("EN_RU"),
        RU_EN("RU_EN"),
    }
}
