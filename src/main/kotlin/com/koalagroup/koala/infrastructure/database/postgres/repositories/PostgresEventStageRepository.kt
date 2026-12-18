package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.EventStage
import com.koalagroup.koala.domain.repositories.EventStageRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventStageJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class PostgresEventStageRepository(
    private val stageJpaRepository: PostgresEventStageJpaRepository
) : EventStageRepository {
    @Transactional
    override fun save(stage: EventStage): EventStage =
        stageJpaRepository.saveAndFlush(stage.toEntity()).toDomain()

    @Transactional
    override fun saveAll(stages: List<EventStage>): List<EventStage> =
        stageJpaRepository.saveAllAndFlush(stages.map { it.toEntity() }).map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): EventStage? =
        stageJpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    @Transactional
    override fun lockById(id: UUID): EventStage? =
        stageJpaRepository.findByIdForUpdate(id)?.toDomain()

    @Transactional(readOnly = true)
    override fun findByEventIdInOrder(eventId: UUID): List<EventStage> =
        stageJpaRepository.findAllByEventIdOrderBySortOrderAscIdAsc(eventId).map { it.toDomain() }

    @Transactional
    override fun deleteById(id: UUID) {
        stageJpaRepository.deleteById(id)
        stageJpaRepository.flush()
    }
}
