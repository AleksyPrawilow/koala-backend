package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.Answer
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class SaveAnswerRequest(
    @field:NotNull(message = "Task id is required.")
    var taskId: UUID? = null,

    @field:NotNull(message = "Answer is required.")
    @field:Size(max = 10000, message = "Answer cannot exceed 10000 characters.")
    @field:Schema(description = "Answer text. An empty string clears the answer.")
    var answer: String? = null
)

data class AnswerDto(
    val id: UUID,
    val taskId: UUID,
    val answer: String,
    val createdAt: Instant?,
    val lastUpdatedAt: Instant?
)

fun Answer.toDto(): AnswerDto =
    AnswerDto(
        id = id ?: error("Answer id must not be null when mapping to AnswerDto"),
        taskId = taskId,
        answer = answer,
        createdAt = createdAt,
        lastUpdatedAt = lastUpdatedAt
    )
