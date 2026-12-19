package ru.tlearn.api.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty

data class NewCard(
    @get:JsonProperty("direction", required = true)
    override val direction: Card.Direction,
    @get:JsonProperty("word", required = true)
    override val word: Word,
) : Card {
    @get:JsonIgnore
    override val cardType: Card.CardType = Card.CardType.NEW
}
