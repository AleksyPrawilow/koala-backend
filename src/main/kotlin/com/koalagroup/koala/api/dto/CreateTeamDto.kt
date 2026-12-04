package com.koalagroup.koala.api.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateTeamMemberDto(
    @field:NotBlank(message = "First name is required.")
    @field:Size(max = 100, message = "First name cannot exceed 100 characters.")
    @field:Schema(description = "Team member's first name.", example = "Michał")
    val firstName: String = "",

    @field:NotBlank(message = "Last name is required.")
    @field:Size(max = 100, message = "Last name cannot exceed 100 characters.")
    @field:Schema(description = "Team member's last name.", example = "Nowak")
    val lastName: String = ""
)

data class CreateTeamDto(
    @field:NotNull(message = "Event id is required.")
    @field:Schema(description = "Identifier of the published competition event.")
    val eventId: UUID? = null,

    @field:NotNull(message = "School id is required.")
    @field:Schema(description = "Identifier of the school represented by the team.")
    val schoolId: UUID? = null,

    @field:NotBlank(message = "Team name is required.")
    @field:Size(max = 50, message = "Team name cannot exceed 50 characters.")
    @field:Schema(description = "Unique team name within the event (up to 50 characters).", example = "Matematyczne Koale")
    val name: String = "",

    @field:NotNull(message = "Team members are required.")
    @field:Size(min = 2, max = 3, message = "A team must have 2 or 3 additional members besides the captain.")
    @field:Valid
    @field:Schema(description = "2 or 3 additional team members (making 3-4 participants total including the captain).")
    val members: List<CreateTeamMemberDto> = emptyList()
)
