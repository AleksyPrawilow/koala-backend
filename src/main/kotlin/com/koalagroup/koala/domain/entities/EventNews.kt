package com.koalagroup.koala.domain.entities

import java.time.Instant

data class EventNews(
    val id: Long? = null,
    val title: String,
    val content: String,
    val createdAt: Instant? = null
)
