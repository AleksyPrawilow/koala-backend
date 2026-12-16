package com.koalagroup.koala.infrastructure.database.postgres.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "tasks")
class PostgresTaskEntity(
    @Column(name = "stage_id", nullable = false)
    var stageId: UUID,

    @Column(nullable = false, length = 255)
    var title: String,

    @Column(columnDefinition = "text")
    var description: String?,

    @Column(name = "sort_order", nullable = false)
    var sortOrder: Int,

    @Column(name = "auto_check", nullable = false)
    var autoCheck: Boolean = false,

    @Column(name = "expected_answer", columnDefinition = "text")
    var expectedAnswer: String? = null,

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

interface PostgresTaskJpaRepository : JpaRepository<PostgresTaskEntity, UUID> {
    fun findAllByStageIdOrderBySortOrderAscIdAsc(stageId: UUID): List<PostgresTaskEntity>

    @Query("select max(task.sortOrder) from PostgresTaskEntity task where task.stageId = :stageId")
    fun findMaxSortOrderByStageId(@Param("stageId") stageId: UUID): Int?
}
