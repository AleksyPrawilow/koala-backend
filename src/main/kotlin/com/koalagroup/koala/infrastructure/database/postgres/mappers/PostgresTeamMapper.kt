package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresTeamEntity

fun Team.toEntity(): PostgresTeamEntity =
    PostgresTeamEntity(
        id = id,
        eventId = eventId,
        schoolId = schoolId,
        name = name,
        captainId = captainId,
        members = members,
        status = status,
        guardianId = guardianId,
        guardianConfirmed = guardianConfirmed,
        createdBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

fun PostgresTeamEntity.toDomain(): Team =
    Team(
        id = id,
        eventId = eventId,
        schoolId = schoolId,
        name = name,
        captainId = captainId,
        members = members,
        status = status,
        guardianId = guardianId,
        guardianConfirmed = guardianConfirmed,
        createdBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
