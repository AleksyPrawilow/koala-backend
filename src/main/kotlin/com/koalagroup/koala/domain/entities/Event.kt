package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

data class Event(
    val id: UUID? = null,
    val name: String,
    val description: String? = null,
    val participantCategory: ParticipantCategory,
    val maxTeams: Int,
    val participantNotes: String? = null,
    val status: EventStatus = EventStatus.DRAFT,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val registrationDeadline: OffsetDateTime,
    val createdBy: UUID? = null,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null
)
