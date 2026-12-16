package com.koalagroup.koala.domain.entities

import java.time.Instant
import java.util.UUID

data class Answer(
    val id: UUID? = null,
    val teamId: UUID,
    val taskId: UUID,
    val answer: String = "",
    val status: AnswerStatus = AnswerStatus.DRAFT,
    val createdAt: Instant? = null,
    val lastUpdatedAt: Instant? = null
)
