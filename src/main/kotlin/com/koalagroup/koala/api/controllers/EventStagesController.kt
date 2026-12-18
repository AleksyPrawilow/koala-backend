package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.CurrentActor
import com.koalagroup.koala.api.dto.CreateEventStageRequest
import com.koalagroup.koala.api.dto.EventStageDto
import com.koalagroup.koala.api.dto.ReorderEventStagesRequest
import com.koalagroup.koala.api.dto.UpdateEventStageRequest
import com.koalagroup.koala.api.dto.toDto
import com.koalagroup.koala.domain.services.EventStageService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Available to the organiser who created the event and to administrators. */
@RestController
@RequestMapping("/api/events/{eventId}/stages")
@Tag(name = "Event stages")
class EventStagesController(
    private val eventStageService: EventStageService,
    private val currentActor: CurrentActor
) {
    @GetMapping
    @Operation(summary = "List event stages in their order")
    fun list(@PathVariable eventId: UUID): List<EventStageDto> =
        eventStageService.listByEvent(eventId, currentActor.id(), isAdmin()).map { it.toDto() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a stage at the end of an event")
    fun create(
        @PathVariable eventId: UUID,
        @Valid @RequestBody request: CreateEventStageRequest
    ): EventStageDto =
        eventStageService.create(eventId, currentActor.id(), isAdmin(), request.name!!).toDto()

    @PutMapping("/order")
    @Operation(summary = "Reorder every stage in an event")
    fun reorder(
        @PathVariable eventId: UUID,
        @Valid @RequestBody request: ReorderEventStagesRequest
    ): List<EventStageDto> =
        eventStageService.reorder(eventId, currentActor.id(), isAdmin(), request.stageIds!!).map { it.toDto() }

    @PutMapping("/{stageId}")
    @Operation(summary = "Rename an existing stage in an event")
    fun update(
        @PathVariable eventId: UUID,
        @PathVariable stageId: UUID,
        @Valid @RequestBody request: UpdateEventStageRequest
    ): EventStageDto =
        eventStageService.update(eventId, stageId, currentActor.id(), isAdmin(), request.name!!).toDto()

    @DeleteMapping("/{stageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a stage and its tasks when none of them has answers")
    fun delete(
        @PathVariable eventId: UUID,
        @PathVariable stageId: UUID
    ) {
        eventStageService.delete(eventId, stageId, currentActor.id(), isAdmin())
    }

    private fun isAdmin(): Boolean = currentActor.hasRole("ADMIN")
}
