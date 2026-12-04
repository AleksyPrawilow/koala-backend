package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamMember
import com.koalagroup.koala.domain.entities.TeamStatus
import com.koalagroup.koala.domain.entities.User
import com.koalagroup.koala.domain.exceptions.CaptainAlreadyInEventException
import com.koalagroup.koala.domain.exceptions.TeamEventNotFoundException
import com.koalagroup.koala.domain.exceptions.TeamLimitReachedException
import com.koalagroup.koala.domain.exceptions.TeamNameTakenException
import com.koalagroup.koala.domain.exceptions.TeamRegistrationClosedException
import com.koalagroup.koala.domain.exceptions.UserNotFoundException
import com.koalagroup.koala.domain.repositories.TeamEventLookupRepository
import com.koalagroup.koala.domain.repositories.TeamRepository
import com.koalagroup.koala.domain.repositories.UserRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class TeamService(
    private val teamRepository: TeamRepository,
    private val teamEventLookupRepository: TeamEventLookupRepository,
    private val userRepository: UserRepository,
    private val emailService: EmailService
) {

    @Transactional
    fun createTeam(
        captainId: UUID,
        eventId: UUID,
        schoolId: UUID,
        name: String,
        members: List<TeamMember>
    ): Team {
        val captain = userRepository.findById(captainId)
            ?: throw UserNotFoundException("User $captainId was not found.")

        val event = teamEventLookupRepository.findById(eventId)
            ?: throw TeamEventNotFoundException("Event $eventId was not found.")

        if (event.status != PUBLISHED_STATUS) {
            throw TeamRegistrationClosedException("Registration is only open for published events.")
        }

        if (Instant.now().isAfter(event.registrationDeadline)) {
            throw TeamRegistrationClosedException("Registration deadline for this event has passed.")
        }

        val trimmedName = name.trim()
        val normalizedMembers = members.map {
            TeamMember(
                firstName = it.firstName.trim(),
                lastName = it.lastName.trim()
            )
        }

        if (teamRepository.existsByEventIdAndCaptainId(eventId, captainId)) {
            throw CaptainAlreadyInEventException("You are already a captain of a team in this event.")
        }

        if (teamRepository.existsByEventIdAndNameIgnoreCase(eventId, trimmedName)) {
            throw TeamNameTakenException("A team named '$trimmedName' already exists in this event.")
        }

        if (teamRepository.countByEventId(eventId) >= event.maxTeams) {
            throw TeamLimitReachedException("Maximum number of teams for this event has been reached.")
        }

        val team = Team(
            eventId = eventId,
            schoolId = schoolId,
            name = trimmedName,
            captainId = captainId,
            members = normalizedMembers,
            status = TeamStatus.PENDING,
            createdBy = captainId
        )

        val createdTeam = try {
            teamRepository.create(team)
        } catch (ex: DataIntegrityViolationException) {
            if (teamRepository.existsByEventIdAndCaptainId(eventId, captainId)) {
                throw CaptainAlreadyInEventException("You are already a captain of a team in this event.")
            }
            throw TeamNameTakenException("A team named '$trimmedName' already exists in this event.")
        }

        sendTeamCreatedEmail(captain, createdTeam, event.name)
        return createdTeam
    }

    @Transactional(readOnly = true)
    fun getMyTeams(captainId: UUID): List<Team> = teamRepository.findByCaptainId(captainId)

    private fun sendTeamCreatedEmail(captain: User, team: Team, eventName: String) {
        val subject = "KOALA – drużyna \"${team.name}\" została utworzona"
        val body = buildString {
            appendLine("Cześć ${captain.firstName},")
            appendLine()
            appendLine("Twoja drużyna \"${team.name}\" została pomyślnie zgłoszona do konkursu \"$eventName\".")
            appendLine()
            appendLine("Skład drużyny:")
            appendLine("- ${captain.firstName} ${captain.lastName} (Kapitan)")
            team.members.forEach { member ->
                appendLine("- ${member.firstName} ${member.lastName}")
            }
            appendLine()
            appendLine("Zgłoszenie oczekuje na weryfikację oraz potwierdzenie przez opiekuna drużyny.")
            appendLine()
            appendLine("Pozdrawiamy,")
            append("Zespół KOALA")
        }

        emailService.sendEmail(captain.email, subject, body)
    }

    companion object {
        private const val PUBLISHED_STATUS = "PUBLISHED"
    }
}
