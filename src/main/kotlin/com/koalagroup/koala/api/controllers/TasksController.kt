package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.CurrentActor
import com.koalagroup.koala.api.dto.CreateTaskRequest
import com.koalagroup.koala.api.dto.ReorderTasksRequest
import com.koalagroup.koala.api.dto.TaskDto
import com.koalagroup.koala.api.dto.UpdateTaskRequest
import com.koalagroup.koala.api.dto.toDto
import com.koalagroup.koala.api.dto.toParticipantDto
import com.koalagroup.koala.domain.exceptions.FieldValidationException
import com.koalagroup.koala.domain.services.TaskService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("/api/events")
@Tag(name = "Tasks")
class TasksController(
    private val taskService: TaskService,
    private val currentActor: CurrentActor
) {
    @PostMapping("/{eventId}/tasks")
    @Operation(summary = "Create a task in an event stage")
    fun create(
        @PathVariable eventId: UUID,
        @Valid @RequestBody request: CreateTaskRequest
    ): ResponseEntity<TaskDto> {
        val stageId = request.stageId
            ?: throw FieldValidationException(mapOf("stageId" to "Stage id is required."))
        val task = taskService.create(
            eventId = eventId,
            stageId = stageId,
            actorId = currentActor.id(),
            isAdmin = currentActor.hasRole("ADMIN"),
            title = request.title,
            description = request.description,
            autoCheck = request.autoCheck,
            expectedAnswer = request.expectedAnswer
        )
        val dto = task.toDto(eventId)
        return ResponseEntity.created(URI.create("/api/events/$eventId/tasks/${dto.id}")).body(dto)
    }

    @GetMapping("/{eventId}/tasks")
    @Operation(summary = "List event tasks ordered by stage and task position")
    fun list(@PathVariable eventId: UUID): List<*> {
        val actorId = currentActor.id()
        return if (canManageTasks()) {
            taskService.listByEvent(eventId, actorId, currentActor.hasRole("ADMIN"))
                .map { it.toDto(eventId) }
        } else {
            taskService.listForParticipant(eventId, actorId).map { it.toParticipantDto(eventId) }
        }
    }

    @GetMapping("/{eventId}/tasks/{taskId}")
    @Operation(summary = "Get a task")
    fun get(
        @PathVariable eventId: UUID,
        @PathVariable taskId: UUID
    ): Any {
        val actorId = currentActor.id()
        return if (canManageTasks()) {
            taskService.getById(eventId, taskId, actorId, currentActor.hasRole("ADMIN"))
                .toDto(eventId)
        } else {
            taskService.getForParticipant(eventId, taskId, actorId).toParticipantDto(eventId)
        }
    }

    @PutMapping("/{eventId}/tasks/{taskId}")
    @Operation(summary = "Update a task")
    fun update(
        @PathVariable eventId: UUID,
        @PathVariable taskId: UUID,
        @Valid @RequestBody request: UpdateTaskRequest
    ): TaskDto =
        taskService.update(
            eventId = eventId,
            taskId = taskId,
            actorId = currentActor.id(),
            isAdmin = currentActor.hasRole("ADMIN"),
            title = request.title,
            description = request.description,
            autoCheck = request.autoCheck,
            expectedAnswer = request.expectedAnswer
        ).toDto(eventId)

    @DeleteMapping("/{eventId}/tasks/{taskId}")
    @Operation(summary = "Delete a task without answers")
    fun delete(
        @PathVariable eventId: UUID,
        @PathVariable taskId: UUID
    ): ResponseEntity<Void> {
        taskService.delete(eventId, taskId, currentActor.id(), currentActor.hasRole("ADMIN"))
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/{eventId}/stages/{stageId}/tasks/order")
    @Operation(summary = "Reorder every task in one event stage")
    fun reorder(
        @PathVariable eventId: UUID,
        @PathVariable stageId: UUID,
        @Valid @RequestBody request: ReorderTasksRequest
    ): List<TaskDto> =
        taskService.reorder(
            eventId = eventId,
            stageId = stageId,
            orderedTaskIds = request.taskIds,
            actorId = currentActor.id(),
            isAdmin = currentActor.hasRole("ADMIN")
        ).map { it.toDto(eventId) }

    private fun canManageTasks(): Boolean =
        currentActor.hasRole("ADMIN") || currentActor.hasRole("ORGANISER")
}
