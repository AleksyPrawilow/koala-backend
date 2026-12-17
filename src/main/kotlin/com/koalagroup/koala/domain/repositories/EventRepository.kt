package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import java.util.UUID

interface EventRepository {
    fun create(event: Event): Event
    fun findById(id: UUID): Event?
    fun lockById(id: UUID): Event?
    fun findByStatusOrderByStartDateAsc(status: EventStatus): List<Event>
    fun existsByName(name: String): Boolean
}
