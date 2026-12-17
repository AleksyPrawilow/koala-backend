package com.koalagroup.koala.infrastructure.database.postgres.entities

import com.koalagroup.koala.domain.entities.TeamMember
import com.koalagroup.koala.domain.entities.TeamStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.LockModeType
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.annotations.UpdateTimestamp
import org.hibernate.type.SqlTypes
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "teams")
class PostgresTeamEntity(
    @Column(name = "event_id", nullable = false)
    var eventId: UUID,

    @Column(name = "school_id", nullable = false)
    var schoolId: UUID,

    @Column(nullable = false, length = 255)
    var name: String,

    @Column(name = "captain_id", nullable = false)
    var captainId: UUID,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "members", nullable = false, columnDefinition = "jsonb")
    var members: List<TeamMember> = emptyList(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: TeamStatus = TeamStatus.PENDING,

    @Column(name = "guardian_id")
    var guardianId: UUID? = null,

    @Column(name = "guardian_confirmed", nullable = false)
    var guardianConfirmed: Boolean = false,

    @Column(name = "created_by")
    var createdBy: UUID? = null,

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

interface PostgresTeamJpaRepository : JpaRepository<PostgresTeamEntity, UUID> {
    fun findByCaptainIdOrderByCreatedAtDesc(captainId: UUID): List<PostgresTeamEntity>
    fun findByEventIdAndCaptainId(eventId: UUID, captainId: UUID): PostgresTeamEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select team from PostgresTeamEntity team where team.eventId = :eventId and team.captainId = :captainId")
    fun findByEventIdAndCaptainIdForUpdate(
        @Param("eventId") eventId: UUID,
        @Param("captainId") captainId: UUID
    ): PostgresTeamEntity?

    fun existsByEventIdAndCaptainIdAndStatus(eventId: UUID, captainId: UUID, status: TeamStatus): Boolean
    fun existsByEventIdAndNameIgnoreCase(eventId: UUID, name: String): Boolean
    fun existsByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Boolean
    fun countByEventId(eventId: UUID): Long
}
