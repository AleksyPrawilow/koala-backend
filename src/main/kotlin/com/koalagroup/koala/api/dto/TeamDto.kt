package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamMember
import com.koalagroup.koala.domain.entities.TeamStatus
import java.time.Instant
import java.util.UUID

data class TeamMemberDto(
    val firstName: String,
    val lastName: String
)

data class TeamDto(
    val id: UUID,
    val eventId: UUID,
    val schoolId: UUID,
    val name: String,
    val captainId: UUID,
    val members: List<TeamMemberDto>,
    val status: TeamStatus,
    val guardianId: UUID?,
    val guardianConfirmed: Boolean,
    val createdAt: Instant?
)

fun TeamMember.toDto(): TeamMemberDto = TeamMemberDto(
    firstName = firstName,
    lastName = lastName
)

fun Team.toTeamDto(): TeamDto = TeamDto(
    id = id ?: error("Team id must not be null when mapping to TeamDto"),
    eventId = eventId,
    schoolId = schoolId,
    name = name,
    captainId = captainId,
    members = members.map { it.toDto() },
    status = status,
    guardianId = guardianId,
    guardianConfirmed = guardianConfirmed,
    createdAt = createdAt
)
