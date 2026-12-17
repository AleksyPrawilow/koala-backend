package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamStatus
import com.koalagroup.koala.domain.repositories.TeamRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresTeamJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class PostgresTeamRepository(
    private val teamJpaRepository: PostgresTeamJpaRepository
) : TeamRepository {

    override fun create(team: Team): Team =
        teamJpaRepository.saveAndFlush(team.toEntity()).toDomain()

    override fun findByCaptainId(captainId: UUID): List<Team> =
        teamJpaRepository.findByCaptainIdOrderByCreatedAtDesc(captainId).map { it.toDomain() }

    override fun findByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team? =
        teamJpaRepository.findByEventIdAndCaptainId(eventId, captainId)?.toDomain()

    override fun lockByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team? =
        teamJpaRepository.findByEventIdAndCaptainIdForUpdate(eventId, captainId)?.toDomain()

    override fun existsByEventIdAndCaptainIdAndStatus(eventId: UUID, captainId: UUID, status: TeamStatus): Boolean =
        teamJpaRepository.existsByEventIdAndCaptainIdAndStatus(eventId, captainId, status)

    override fun existsByEventIdAndNameIgnoreCase(eventId: UUID, name: String): Boolean =
        teamJpaRepository.existsByEventIdAndNameIgnoreCase(eventId, name)

    override fun existsByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Boolean =
        teamJpaRepository.existsByEventIdAndCaptainId(eventId, captainId)

    override fun countByEventId(eventId: UUID): Long =
        teamJpaRepository.countByEventId(eventId)
}
