package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.Task
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class CreateTaskRequest(
    @field:NotNull(message = "Stage id is required.")
    val stageId: UUID? = null,

    @field:NotBlank(message = "Task title is required.")
    @field:Size(max = 255, message = "Task title cannot exceed 255 characters.")
    val title: String = "",

    val description: String? = null,
    val autoCheck: Boolean = false,
    val expectedAnswer: String? = null
)

data class UpdateTaskRequest(
    @field:NotBlank(message = "Task title is required.")
    @field:Size(max = 255, message = "Task title cannot exceed 255 characters.")
    val title: String = "",

    val description: String? = null,
    val autoCheck: Boolean = false,
    val expectedAnswer: String? = null
)

data class ReorderTasksRequest(
    @field:NotNull(message = "Task ids are required.")
    @field:Schema(description = "Every task id in this stage, in the desired order.")
    val taskIds: List<UUID> = emptyList()
)

data class TaskDto(
    val id: UUID,
    val eventId: UUID,
    val stageId: UUID,
    val title: String,
    val description: String?,
    val sortOrder: Int,
    val autoCheck: Boolean,
    val expectedAnswer: String?,
    val createdAt: Instant?,
    val updatedAt: Instant?
)

data class ParticipantTaskDto(
    val id: UUID,
    val eventId: UUID,
    val stageId: UUID,
    val title: String,
    val description: String?,
    val sortOrder: Int,
    val autoCheck: Boolean
)

fun Task.toDto(eventId: UUID): TaskDto =
    TaskDto(
        id = id ?: error("Task id must not be null when mapping to TaskDto"),
        eventId = eventId,
        stageId = stageId,
        title = title,
        description = description,
        sortOrder = sortOrder,
        autoCheck = autoCheck,
        expectedAnswer = expectedAnswer,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

fun Task.toParticipantDto(eventId: UUID): ParticipantTaskDto =
    ParticipantTaskDto(
        id = id ?: error("Task id must not be null when mapping to ParticipantTaskDto"),
        eventId = eventId,
        stageId = stageId,
        title = title,
        description = description,
        sortOrder = sortOrder,
        autoCheck = autoCheck
    )
