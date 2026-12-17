package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.repositories.EventRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class PostgresEventRepository(
    private val jpaRepository: PostgresEventJpaRepository
) : EventRepository {
    /** Flushed right away, so a unique name violation surfaces here and not at commit time. */
    @Transactional
    override fun create(event: Event): Event {
        return jpaRepository.saveAndFlush(event.toEntity()).toDomain()
    }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Event? {
        return jpaRepository.findById(id).map { it.toDomain() }.orElse(null)
    }

    @Transactional
    override fun lockById(id: UUID): Event? {
        return jpaRepository.findByIdForUpdate(id)?.toDomain()
    }

    @Transactional(readOnly = true)
    override fun findByStatusOrderByStartDateAsc(status: EventStatus): List<Event> {
        return jpaRepository.findAllByStatusOrderByStartDateAscNameAsc(status).map { it.toDomain() }
    }

    @Transactional(readOnly = true)
    override fun existsByName(name: String): Boolean {
        return jpaRepository.existsByNameIgnoreCase(name)
    }
}
