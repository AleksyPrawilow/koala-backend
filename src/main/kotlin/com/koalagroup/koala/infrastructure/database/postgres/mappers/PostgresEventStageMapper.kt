package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.EventStage
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventStageEntity

fun EventStage.toEntity(): PostgresEventStageEntity =
    PostgresEventStageEntity(
        eventId = eventId,
        name = name,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt,
        id = id
    )

fun PostgresEventStageEntity.toDomain(): EventStage =
    EventStage(
        id = id,
        eventId = eventId,
        name = name,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
