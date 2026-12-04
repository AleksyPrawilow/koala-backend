package com.koalagroup.koala.api.controllers

import com.koalagroup.koala.api.CurrentActor
import com.koalagroup.koala.api.dto.CreateTeamDto
import com.koalagroup.koala.api.dto.TeamDto
import com.koalagroup.koala.api.dto.toTeamDto
import com.koalagroup.koala.domain.entities.TeamMember
import com.koalagroup.koala.domain.services.TeamService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("api/teams")
@Tag(name = "Teams")
class TeamsController(
    private val teamService: TeamService,
    private val currentActor: CurrentActor
) {

    @PostMapping
    @Operation(
        summary = "Create and register a team",
        description = "Creates a team for a published competition event. The authenticated student automatically becomes the team captain."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Team created and confirmation email dispatched."),
            ApiResponse(responseCode = "400", description = "Invalid input data or registration for the event is closed."),
            ApiResponse(responseCode = "401", description = "Authentication required."),
            ApiResponse(responseCode = "403", description = "Only students (USER role) can create teams."),
            ApiResponse(responseCode = "404", description = "Event or captain user not found."),
            ApiResponse(responseCode = "409", description = "Team name already taken, captain already has a team in this event, or team limit reached.")
        ]
    )
    fun createTeam(@Valid @RequestBody request: CreateTeamDto): ResponseEntity<TeamDto> {
        val captainId = currentActor.id()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        val team = teamService.createTeam(
            captainId = captainId,
            eventId = request.eventId!!,
            schoolId = request.schoolId!!,
            name = request.name,
            members = request.members.map { TeamMember(firstName = it.firstName, lastName = it.lastName) }
        )

        return ResponseEntity.status(HttpStatus.CREATED).body(team.toTeamDto())
    }

    @GetMapping("my")
    @Operation(
        summary = "List my teams",
        description = "Returns all teams where the authenticated student is the captain, newest first."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "List of captain's teams."),
            ApiResponse(responseCode = "401", description = "Authentication required."),
            ApiResponse(responseCode = "403", description = "Only students (USER role) can access this endpoint.")
        ]
    )
    fun getMyTeams(): ResponseEntity<List<TeamDto>> {
        val captainId = currentActor.id()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        val teams = teamService.getMyTeams(captainId).map { it.toTeamDto() }
        return ResponseEntity.ok(teams)
    }
}
