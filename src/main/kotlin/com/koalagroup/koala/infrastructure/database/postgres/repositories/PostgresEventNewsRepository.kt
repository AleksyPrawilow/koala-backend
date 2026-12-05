package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.EventNews
import com.koalagroup.koala.domain.repositories.EventNewsRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventNewsJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class PostgresEventNewsRepository(
    private val jpaRepository: PostgresEventNewsJpaRepository
) : EventNewsRepository {
    @Transactional(readOnly = true)
    override fun findAll(): List<EventNews> =
        jpaRepository.findAll(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))).map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun findById(id: Long): EventNews? =
        jpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    @Transactional
    override fun save(eventNews: EventNews): EventNews =
        jpaRepository.save(eventNews.toEntity()).toDomain()

    @Transactional
    override fun deleteById(id: Long) {
        jpaRepository.deleteById(id)
    }
}
