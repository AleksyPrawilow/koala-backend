package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.EventNews
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

data class EventNewsRequest(
    @field:NotBlank(message = "Title is required.")
    @field:Size(max = 255, message = "Title cannot exceed 255 characters.")
    @field:Schema(example = "Summer festival announcement")
    val title: String,

    @field:NotBlank(message = "Content is required.")
    @field:Schema(example = "The event will take place on July 12.")
    val content: String
)

data class EventNewsDto(
    val id: Long,
    val title: String,
    val content: String,
    val createdAt: Instant
)

fun EventNews.toDto(): EventNewsDto =
    EventNewsDto(
        id = id ?: error("Persisted event news item is missing an id"),
        title = title,
        content = content,
        createdAt = createdAt ?: error("Persisted event news item is missing its creation timestamp")
    )
