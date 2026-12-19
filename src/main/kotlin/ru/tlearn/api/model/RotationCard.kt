package ru.tlearn.api.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

data class RotationCard(
    @get:JsonProperty("direction", required = true)
    override val direction: Card.Direction,
    @get:JsonProperty("word", required = true)
    override val word: Word,
    @get:Min(1)
    @get:Max(6)
    @get:JsonProperty("stage", required = true)
    val stage: Int,
    @get:Min(1)
    @get:Max(6)
    @get:JsonProperty("totalStages", required = true)
    val totalStages: Int,
    @get:JsonProperty("penaltyStep", required = true)
    val penaltyStep: Int,
) : Card {
    @get:JsonIgnore
    override val cardType: Card.CardType = Card.CardType.ROTATION
}
