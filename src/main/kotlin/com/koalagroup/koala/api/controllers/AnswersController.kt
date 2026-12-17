package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.CurrentActor
import com.koalagroup.koala.api.dto.AnswerDto
import com.koalagroup.koala.api.dto.SaveAnswerRequest
import com.koalagroup.koala.api.dto.toDto
import com.koalagroup.koala.domain.services.AnswerService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/events/{eventId}/answers")
@Tag(name = "Answers")
class AnswersController(
    private val answerService: AnswerService,
    private val currentActor: CurrentActor
) {
    @GetMapping
    @Operation(
        summary = "List my team's answers",
        description = "Returns answers of the team whose captain is the authenticated user."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Answers of the team."),
            ApiResponse(responseCode = "401", description = "Authentication required."),
            ApiResponse(responseCode = "403", description = "The user is not the captain of an approved team in this event."),
            ApiResponse(responseCode = "404", description = "Event not found.")
        ]
    )
    fun list(@PathVariable eventId: UUID): List<AnswerDto> =
        answerService.listForCaptain(eventId, currentActor.id()).map { it.toDto() }

    @PostMapping
    @Operation(
        summary = "Save an answer",
        description = "Creates the team's answer to a task or replaces the existing one. Answers can be changed until the event ends."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Answer saved."),
            ApiResponse(responseCode = "400", description = "Invalid input data or the event is not running."),
            ApiResponse(responseCode = "401", description = "Authentication required."),
            ApiResponse(responseCode = "403", description = "The user is not the captain of an approved team in this event."),
            ApiResponse(responseCode = "404", description = "Event not found, or the task does not belong to it.")
        ]
    )
    fun save(
        @PathVariable eventId: UUID,
        @Valid @RequestBody request: SaveAnswerRequest
    ): AnswerDto =
        answerService.save(
            eventId = eventId,
            captainId = currentActor.id(),
            taskId = request.taskId!!,
            text = request.answer!!
        ).toDto()
}
