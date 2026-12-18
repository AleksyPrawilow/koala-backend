package com.koalagroup.koala

import com.koalagroup.koala.domain.entities.Role
import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamEventSummary
import com.koalagroup.koala.domain.entities.TeamMember
import com.koalagroup.koala.domain.entities.TeamStatus
import com.koalagroup.koala.domain.entities.User
import com.koalagroup.koala.domain.entities.UserStatus
import com.koalagroup.koala.domain.exceptions.CaptainAlreadyInEventException
import com.koalagroup.koala.domain.exceptions.TeamEventNotFoundException
import com.koalagroup.koala.domain.exceptions.TeamLimitReachedException
import com.koalagroup.koala.domain.exceptions.TeamNameTakenException
import com.koalagroup.koala.domain.exceptions.TeamRegistrationClosedException
import com.koalagroup.koala.domain.queries.PagedResult
import com.koalagroup.koala.domain.queries.UserQuery
import com.koalagroup.koala.domain.repositories.TeamEventLookupRepository
import com.koalagroup.koala.domain.repositories.TeamRepository
import com.koalagroup.koala.domain.repositories.UserRepository
import com.koalagroup.koala.domain.services.EmailService
import com.koalagroup.koala.domain.services.TeamService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

class TeamServiceTests {

    private data class SentEmail(val to: String, val subject: String, val body: String)

    private class RecordingEmailService : EmailService {
        val sentEmails = mutableListOf<SentEmail>()
        override fun sendEmail(to: String, subject: String, body: String) {
            sentEmails.add(SentEmail(to, subject, body))
        }
    }

    private class FakeTeamRepository(private val failOnCreate: Boolean = false) : TeamRepository {
        val teams = mutableListOf<Team>()

        override fun create(team: Team): Team {
            if (failOnCreate) throw IllegalStateException("DB error")
            val saved = team.copy(id = UUID.randomUUID(), createdAt = Instant.now(), updatedAt = Instant.now())
            teams.add(saved)
            return saved
        }

        override fun findByCaptainId(captainId: UUID): List<Team> =
            teams.filter { it.captainId == captainId }

        override fun findByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team? =
            teams.find { it.eventId == eventId && it.captainId == captainId }

        override fun lockByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Team? =
            findByEventIdAndCaptainId(eventId, captainId)

        override fun existsByEventIdAndCaptainIdAndStatus(
            eventId: UUID,
            captainId: UUID,
            status: TeamStatus
        ): Boolean =
            teams.any { it.eventId == eventId && it.captainId == captainId && it.status == status }

        override fun existsByEventIdAndNameIgnoreCase(eventId: UUID, name: String): Boolean =
            teams.any { it.eventId == eventId && it.name.equals(name, ignoreCase = true) }

        override fun existsByEventIdAndCaptainId(eventId: UUID, captainId: UUID): Boolean =
            teams.any { it.eventId == eventId && it.captainId == captainId }

        override fun countByEventId(eventId: UUID): Long =
            teams.count { it.eventId == eventId }.toLong()
    }

    private fun userRepository(captain: User) = object : UserRepository {
        override fun findById(id: UUID): User? = if (id == captain.id) captain else null
        override fun create(user: User): User = throw UnsupportedOperationException()
        override fun findByEmail(email: String): User? = throw UnsupportedOperationException()
        override fun search(query: UserQuery): PagedResult<User> = throw UnsupportedOperationException()
        override fun update(user: User): User = throw UnsupportedOperationException()
        override fun countByRoleAndStatus(roleName: String, status: UserStatus): Long = throw UnsupportedOperationException()
    }

    private fun eventLookup(event: TeamEventSummary?) = object : TeamEventLookupRepository {
        override fun findById(eventId: UUID): TeamEventSummary? = if (event?.id == eventId) event else null
    }

    private val captainId = UUID.randomUUID()
    private val eventId = UUID.randomUUID()
    private val schoolId = UUID.randomUUID()

    private val captain = User(
        id = captainId,
        firstName = "Zofia",
        lastName = "Kowalska",
        email = "z.kowalska@lo.edu.pl",
        role = Role(2L, "USER"),
        passwordHash = "hash",
        passwordSalt = "-"
    )

    private val publishedEvent = TeamEventSummary(
        id = eventId,
        name = "KOALA 2026/2027",
        status = "PUBLISHED",
        maxTeams = 10,
        registrationDeadline = Instant.now().plus(7, ChronoUnit.DAYS)
    )

    private val sampleMembers = listOf(
        TeamMember("Michał", "Nowak"),
        TeamMember("Lena", "Zielińska")
    )

    @Test
    fun `sends confirmation email to captain after creating a team`() {
        val teamRepo = FakeTeamRepository()
        val emailService = RecordingEmailService()
        val service = TeamService(teamRepo, eventLookup(publishedEvent), userRepository(captain), emailService)

        val created = service.createTeam(
            captainId = captainId,
            eventId = eventId,
            schoolId = schoolId,
            name = "  Matematyczne Koale  ",
            members = sampleMembers
        )

        assertEquals("Matematyczne Koale", created.name)
        assertEquals(TeamStatus.APPROVED, created.status)
        assertEquals(1, emailService.sentEmails.size)

        val email = emailService.sentEmails.single()
        assertEquals("z.kowalska@lo.edu.pl", email.to)
        assertEquals("KOALA – drużyna \"Matematyczne Koale\" została utworzona", email.subject)
        assertTrue(email.body.contains("Cześć Zofia,"))
        assertTrue(email.body.contains("Matematyczne Koale"))
        assertTrue(email.body.contains("KOALA 2026/2027"))
        assertTrue(email.body.contains("- Zofia Kowalska (Kapitan)"))
        assertTrue(email.body.contains("- Michał Nowak"))
        assertTrue(email.body.contains("- Lena Zielińska"))
    }

    @Test
    fun `does not send email when event does not exist`() {
        val teamRepo = FakeTeamRepository()
        val emailService = RecordingEmailService()
        val service = TeamService(teamRepo, eventLookup(null), userRepository(captain), emailService)

        assertThrows<TeamEventNotFoundException> {
            service.createTeam(captainId, eventId, schoolId, "Koale", sampleMembers)
        }

        assertTrue(emailService.sentEmails.isEmpty())
    }

    @Test
    fun `does not send email when event is not published or deadline has passed`() {
        val emailService = RecordingEmailService()
        val draftEvent = publishedEvent.copy(status = "DRAFT")
        val draftService = TeamService(FakeTeamRepository(), eventLookup(draftEvent), userRepository(captain), emailService)

        assertThrows<TeamRegistrationClosedException> {
            draftService.createTeam(captainId, eventId, schoolId, "Koale", sampleMembers)
        }

        val expiredEvent = publishedEvent.copy(registrationDeadline = Instant.now().minus(1, ChronoUnit.HOURS))
        val expiredService = TeamService(FakeTeamRepository(), eventLookup(expiredEvent), userRepository(captain), emailService)

        assertThrows<TeamRegistrationClosedException> {
            expiredService.createTeam(captainId, eventId, schoolId, "Koale", sampleMembers)
        }

        assertTrue(emailService.sentEmails.isEmpty())
    }

    @Test
    fun `does not send email when team name is taken, captain already registered, or max teams reached`() {
        val teamRepo = FakeTeamRepository()
        val emailService = RecordingEmailService()
        val limitedEvent = publishedEvent.copy(maxTeams = 1)
        val service = TeamService(teamRepo, eventLookup(limitedEvent), userRepository(captain), emailService)

        service.createTeam(captainId, eventId, schoolId, "Koale", sampleMembers)
        assertEquals(1, emailService.sentEmails.size)

        assertThrows<CaptainAlreadyInEventException> {
            service.createTeam(captainId, eventId, schoolId, "Inna Nazwa", sampleMembers)
        }

        val otherCaptain = captain.copy(id = UUID.randomUUID(), email = "other@lo.edu.pl")
        val otherService = TeamService(teamRepo, eventLookup(limitedEvent), userRepository(otherCaptain), emailService)

        assertThrows<TeamNameTakenException> {
            otherService.createTeam(otherCaptain.id!!, eventId, schoolId, "KOALE", sampleMembers)
        }

        assertThrows<TeamLimitReachedException> {
            otherService.createTeam(otherCaptain.id!!, eventId, schoolId, "Nowa Drużyna", sampleMembers)
        }

        assertEquals(1, emailService.sentEmails.size)
    }

    @Test
    fun `does not send email when team persistence fails`() {
        val teamRepo = FakeTeamRepository(failOnCreate = true)
        val emailService = RecordingEmailService()
        val service = TeamService(teamRepo, eventLookup(publishedEvent), userRepository(captain), emailService)

        assertThrows<IllegalStateException> {
            service.createTeam(captainId, eventId, schoolId, "Koale", sampleMembers)
        }

        assertTrue(emailService.sentEmails.isEmpty())
    }
}
