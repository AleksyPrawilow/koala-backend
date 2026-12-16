package com.koalagroup.koala.infrastructure.database.postgres.entities

import com.koalagroup.koala.domain.entities.AnswerStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "answers")
class PostgresAnswerEntity(
    @Column(name = "team_id", nullable = false)
    var teamId: UUID,

    @Column(name = "task_id", nullable = false)
    var taskId: UUID,

    @Column(nullable = false, columnDefinition = "text")
    var answer: String = "",

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: AnswerStatus = AnswerStatus.DRAFT,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @UpdateTimestamp
    @Column(name = "last_updated_at", nullable = false)
    var lastUpdatedAt: Instant? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null
)

interface PostgresAnswerJpaRepository : JpaRepository<PostgresAnswerEntity, UUID> {
    fun findByTeamIdAndTaskId(teamId: UUID, taskId: UUID): PostgresAnswerEntity?
    fun findAllByTeamIdOrderByCreatedAtAscIdAsc(teamId: UUID): List<PostgresAnswerEntity>
    fun existsByTaskId(taskId: UUID): Boolean
}
