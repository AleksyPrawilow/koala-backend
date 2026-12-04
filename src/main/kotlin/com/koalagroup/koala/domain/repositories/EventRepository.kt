package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Event
import java.util.UUID

interface EventRepository {
    fun create(event: Event): Event
    fun findById(id: UUID): Event?
    fun existsByName(name: String): Boolean
}
