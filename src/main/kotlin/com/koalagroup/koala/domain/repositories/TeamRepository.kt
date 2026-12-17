package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamStatus
import java.util.UUID

interface TeamRepository {
    fun create(team: Team): Team
    fun findByCaptainId(captainId: UUID): List<Team>
    fun findByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team?
    fun lockByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team?
    fun existsByEventIdAndCaptainIdAndStatus(eventId: UUID, captainId: UUID, status: TeamStatus): Boolean
    fun existsByEventIdAndNameIgnoreCase(eventId: UUID, name: String): Boolean
    fun existsByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Boolean
    fun countByEventId(eventId: UUID): Long
}
