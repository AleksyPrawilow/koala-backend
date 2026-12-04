package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.util.UUID

/** Lightweight read-only view of an event row needed to validate team registration. */
data class TeamEventSummary(
    val id: UUID,
    val name: String,
    val status: String,
    val maxTeams: Int,
    val registrationDeadline: Instant
)
