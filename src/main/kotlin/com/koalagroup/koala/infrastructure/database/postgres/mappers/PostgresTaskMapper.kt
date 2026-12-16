package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.Task
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresTaskEntity

fun Task.toEntity(): PostgresTaskEntity =
    PostgresTaskEntity(
        stageId = stageId,
        title = title,
        description = description,
        sortOrder = sortOrder,
        autoCheck = autoCheck,
        expectedAnswer = expectedAnswer,
        createdAt = createdAt,
        updatedAt = updatedAt,
        id = id
    )

fun PostgresTaskEntity.toDomain(): Task =
    Task(
        id = id,
        stageId = stageId,
        title = title,
        description = description,
        sortOrder = sortOrder,
        autoCheck = autoCheck,
        expectedAnswer = expectedAnswer,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
