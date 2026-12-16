package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.util.UUID

data class Task(
    val id: UUID? = null,
    val stageId: UUID,
    val title: String,
    val description: String? = null,
    val sortOrder: Int,
    val autoCheck: Boolean = false,
    val expectedAnswer: String? = null,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null
)
