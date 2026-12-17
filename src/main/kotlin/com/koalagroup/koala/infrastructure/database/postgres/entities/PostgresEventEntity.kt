package com.koalagroup.koala.infrastructure.database.postgres.entities

import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.entities.ParticipantCategory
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
import org.hibernate.annotations.UpdateTimestamp
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "events")
class PostgresEventEntity(
    @Column(nullable = false)
    var name: String,

    @Column
    var description: String?,

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_category", nullable = false, length = 20)
    var participantCategory: ParticipantCategory,

    @Column(name = "max_teams", nullable = false)
    var maxTeams: Int,

    @Column(name = "participant_notes")
    var participantNotes: String?,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: EventStatus = EventStatus.DRAFT,

    @Column(name = "start_date", nullable = false)
    var startDate: LocalDate,

    @Column(name = "end_date", nullable = false)
    var endDate: LocalDate,

    @Column(name = "registration_deadline", nullable = false)
    var registrationDeadline: OffsetDateTime,

    /** Only the id is mapped: loading the whole creator account is never needed here. */
    @Column(name = "created_by", updatable = false)
    var createdBy: UUID?,

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null,

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID?
)

interface PostgresEventJpaRepository : JpaRepository<PostgresEventEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from PostgresEventEntity event where event.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): PostgresEventEntity?

    fun existsByNameIgnoreCase(name: String): Boolean
    fun findAllByStatusOrderByStartDateAscNameAsc(status: EventStatus): List<PostgresEventEntity>
}
