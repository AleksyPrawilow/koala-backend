package com.koalagroup.koala.infrastructure.database.postgres.mappers

import com.koalagroup.koala.domain.entities.EventNews
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventNewsEntity

fun EventNews.toEntity(): PostgresEventNewsEntity =
    PostgresEventNewsEntity(
        title = title,
        content = content,
        createdAt = createdAt,
        id = id
    )

fun PostgresEventNewsEntity.toDomain(): EventNews =
    EventNews(
        id = id,
        title = title,
        content = content,
        createdAt = createdAt
    )
