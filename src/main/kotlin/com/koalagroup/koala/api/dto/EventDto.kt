package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.entities.ParticipantCategory
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

data class EventDto(
    @field:Schema(description = "Event id.")
    val id: UUID,
    @field:Schema(example = "Koala 2026 - SP")
    val name: String,
    val description: String?,
    @field:Schema(example = "PRIMARY")
    val participantCategory: ParticipantCategory,
    @field:Schema(example = "30")
    val maxTeams: Int,
    val participantNotes: String?,
    @field:Schema(description = "Event status. New events are DRAFT.", example = "DRAFT")
    val status: EventStatus,
    @field:Schema(example = "2026-03-01")
    val startDate: LocalDate,
    @field:Schema(example = "2026-06-15")
    val endDate: LocalDate,
    @field:Schema(example = "2026-03-07T22:59:00Z")
    val registrationDeadline: OffsetDateTime,
    @field:Schema(description = "Id of the user who created the event.")
    val createdBy: UUID?,
    val createdAt: Instant?,
    val updatedAt: Instant?
)

fun Event.toEventDto(): EventDto {
    return EventDto(
        id = this.id ?: error("Persisted event is missing an id"),
        name = this.name,
        description = this.description,
        participantCategory = this.participantCategory,
        maxTeams = this.maxTeams,
        participantNotes = this.participantNotes,
        status = this.status,
        startDate = this.startDate,
        endDate = this.endDate,
        registrationDeadline = this.registrationDeadline,
        createdBy = this.createdBy,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt
    )
}
