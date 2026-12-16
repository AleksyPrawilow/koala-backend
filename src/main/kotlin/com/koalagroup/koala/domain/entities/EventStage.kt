package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.util.UUID

data class EventStage(
    val id: UUID? = null,
    val eventId: UUID,
    val name: String,
    val sortOrder: Int,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null
)
