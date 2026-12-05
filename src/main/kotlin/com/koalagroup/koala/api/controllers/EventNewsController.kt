package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.dto.EventNewsDto
import com.koalagroup.koala.api.dto.EventNewsRequest
import com.koalagroup.koala.api.dto.toDto
import com.koalagroup.koala.domain.services.EventNewsService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/event-news")
@Tag(name = "Event news")
class EventNewsController(
    private val eventNewsService: EventNewsService
) {
    @GetMapping
    @Operation(summary = "List event news")
    fun getAll(): List<EventNewsDto> = eventNewsService.getAll().map { it.toDto() }

    @GetMapping("/{id}")
    @Operation(summary = "Get event news")
    fun getById(@PathVariable id: Long): EventNewsDto = eventNewsService.getById(id).toDto()

    @PostMapping
    @Operation(summary = "Create event news")
    fun create(@Valid @RequestBody request: EventNewsRequest): ResponseEntity<EventNewsDto> =
        ResponseEntity.status(HttpStatus.CREATED)
            .body(eventNewsService.create(request.title, request.content).toDto())

    @PutMapping("/{id}")
    @Operation(summary = "Update event news")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: EventNewsRequest
    ): EventNewsDto = eventNewsService.update(id, request.title, request.content).toDto()

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete event news")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        eventNewsService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
