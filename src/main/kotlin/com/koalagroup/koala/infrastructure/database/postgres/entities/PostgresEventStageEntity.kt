package com.koalagroup.koala.infrastructure.database.postgres.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.LockModeType
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "event_stages")
class PostgresEventStageEntity(
    @Column(name = "event_id", nullable = false)
    var eventId: UUID,

    @Column(nullable = false, length = 255)
    var name: String,

    @Column(name = "sort_order", nullable = false)
    var sortOrder: Int,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null
)

interface PostgresEventStageJpaRepository : JpaRepository<PostgresEventStageEntity, UUID> {
    fun findAllByEventIdOrderBySortOrderAscIdAsc(eventId: UUID): List<PostgresEventStageEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select stage from PostgresEventStageEntity stage where stage.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): PostgresEventStageEntity?
}
