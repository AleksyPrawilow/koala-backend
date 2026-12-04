package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.TeamEventSummary
import com.koalagroup.koala.domain.repositories.TeamEventLookupRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.OffsetDateTime
import java.util.UUID

@Repository
class PostgresTeamEventLookupRepository(
    private val jdbcTemplate: JdbcTemplate
) : TeamEventLookupRepository {

    override fun findById(eventId: UUID): TeamEventSummary? {
        return jdbcTemplate.query(
            """
            SELECT id, name, status, max_teams, registration_deadline
            FROM events
            WHERE id = ?
            """.trimIndent(),
            { rs, _ ->
                TeamEventSummary(
                    id = rs.getObject("id", UUID::class.java),
                    name = rs.getString("name"),
                    status = rs.getString("status"),
                    maxTeams = rs.getInt("max_teams"),
                    registrationDeadline = rs.getObject("registration_deadline", OffsetDateTime::class.java).toInstant()
                )
            },
            eventId
        ).firstOrNull()
    }
}
