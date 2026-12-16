package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.CurrentActor
import com.koalagroup.koala.api.dto.CreateEventDto
import com.koalagroup.koala.api.dto.EventDto
import com.koalagroup.koala.api.dto.toEvent
import com.koalagroup.koala.api.dto.toEventDto
import com.koalagroup.koala.domain.services.EventService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("api/events")
@Tag(name = "Events")
class EventsController(
    private val eventService: EventService,
    private val currentActor: CurrentActor
) {
    @PostMapping
    @Operation(
        summary = "Create an event",
        description = "Creates a new event (contest edition) as a DRAFT. Available to organisers and administrators. " +
            "Invalid data returns 400 with the details per field."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Event created. The Location header points to the new event."),
            ApiResponse(responseCode = "400", description = "Missing or invalid fields, or inconsistent dates."),
            ApiResponse(responseCode = "401", description = "Not logged in."),
            ApiResponse(responseCode = "403", description = "Only organisers and administrators can create events."),
            ApiResponse(responseCode = "409", description = "An event with this name already exists.")
        ]
    )
    fun createEvent(@Valid @RequestBody request: CreateEventDto): ResponseEntity<EventDto> {
        val event = eventService.create(currentActor.id(), request.toEvent()).toEventDto()
        return ResponseEntity.created(URI.create("/api/events/${event.id}")).body(event)
    }

    @GetMapping
    @Operation(
        summary = "List published events",
        description = "Returns all published events ordered by start date ascending."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Published events."),
            ApiResponse(responseCode = "401", description = "Not logged in.")
        ]
    )
    fun listEvents(): ResponseEntity<List<EventDto>> {
        return ResponseEntity.ok(eventService.listPublished().map { it.toEventDto() })
    }

    @GetMapping("{id}")
    @Operation(summary = "Get an event", description = "Returns the details of one event.")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "The event."),
            ApiResponse(responseCode = "400", description = "Malformed event id."),
            ApiResponse(responseCode = "401", description = "Not logged in."),
            ApiResponse(responseCode = "404", description = "Event not found.")
        ]
    )
    fun getEvent(@PathVariable id: UUID): ResponseEntity<EventDto> {
        return ResponseEntity.ok(eventService.getById(id).toEventDto())
    }
}
