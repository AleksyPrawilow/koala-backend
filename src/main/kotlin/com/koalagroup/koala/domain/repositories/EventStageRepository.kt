package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.EventStage
import java.util.UUID

interface EventStageRepository {
    fun save(stage: EventStage): EventStage
    fun saveAll(stages: List<EventStage>): List<EventStage>
    fun findById(id: UUID): EventStage?
    fun lockById(id: UUID): EventStage?
    fun findByEventIdInOrder(eventId: UUID): List<EventStage>
    fun deleteById(id: UUID)
}
