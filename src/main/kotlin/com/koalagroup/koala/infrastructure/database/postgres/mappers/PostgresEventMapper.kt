package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventEntity

fun Event.toEntity(): PostgresEventEntity {
    return PostgresEventEntity(
        id = this.id,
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

fun PostgresEventEntity.toDomain(): Event {
    return Event(
        id = this.id,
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
