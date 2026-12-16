package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.Answer
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresAnswerEntity

fun Answer.toEntity(): PostgresAnswerEntity =
    PostgresAnswerEntity(
        teamId = teamId,
        taskId = taskId,
        answer = answer,
        status = status,
        createdAt = createdAt,
        lastUpdatedAt = lastUpdatedAt,
        id = id
    )

fun PostgresAnswerEntity.toDomain(): Answer =
    Answer(
        id = id,
        teamId = teamId,
        taskId = taskId,
        answer = answer,
        status = status,
        createdAt = createdAt,
        lastUpdatedAt = lastUpdatedAt
    )
