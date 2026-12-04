package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.util.UUID

data class Team(
    val id: UUID? = null,
    val eventId: UUID,
    val schoolId: UUID,
    val name: String,
    val captainId: UUID,
    val members: List<TeamMember> = emptyList(),
    val status: TeamStatus = TeamStatus.PENDING,
    val guardianId: UUID? = null,
    val guardianConfirmed: Boolean = false,
    val createdBy: UUID? = null,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null
)
