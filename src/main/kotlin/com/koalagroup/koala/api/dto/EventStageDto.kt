package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.EventStage
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateEventStageRequest(
    @field:NotBlank(message = "Stage name is required.")
    @field:Size(max = 255, message = "Stage name cannot exceed 255 characters.")
    var name: String? = null
)

data class UpdateEventStageRequest(
    @field:NotBlank(message = "Stage name is required.")
    @field:Size(max = 255, message = "Stage name cannot exceed 255 characters.")
    var name: String? = null
)

data class ReorderEventStagesRequest(
    @field:NotNull(message = "Stage ids are required.")
    @field:Schema(description = "Every stage id in this event, in the desired order.")
    var stageIds: List<UUID>? = null
)

data class EventStageDto(
    val id: UUID,
    val eventId: UUID,
    val name: String,
    val sortOrder: Int
)

fun EventStage.toDto(): EventStageDto =
    EventStageDto(
        id = id ?: error("Stage id must not be null when mapping to EventStageDto"),
        eventId = eventId,
        name = name,
        sortOrder = sortOrder
    )
