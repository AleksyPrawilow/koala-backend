package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.Answer
import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.entities.Team
import com.koalagroup.koala.domain.entities.TeamStatus
import com.koalagroup.koala.domain.exceptions.AnsweringClosedException
import com.koalagroup.koala.domain.exceptions.EventNotFoundException
import com.koalagroup.koala.domain.exceptions.ForbiddenOperationException
import com.koalagroup.koala.domain.exceptions.TaskNotFoundException
import com.koalagroup.koala.domain.repositories.AnswerRepository
import com.koalagroup.koala.domain.repositories.EventRepository
import com.koalagroup.koala.domain.repositories.EventStageRepository
import com.koalagroup.koala.domain.repositories.TaskRepository
import com.koalagroup.koala.domain.repositories.TeamRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class AnswerService(
    private val eventRepository: EventRepository,
    private val eventStageRepository: EventStageRepository,
    private val taskRepository: TaskRepository,
    private val teamRepository: TeamRepository,
    private val answerRepository: AnswerRepository
) {
    /** Returns the answers of the captain's team. */
    @Transactional(readOnly = true)
    fun listForCaptain(eventId: UUID, captainId: UUID?): List<Answer> {
        findEvent(eventId)
        val team = requireApprovedTeam(captainId?.let { teamRepository.findByEventIdAndCaptainId(eventId, it) })
        return answerRepository.findByTeamId(team.id!!)
    }

    /** Creates the team's answer to a task, or replaces its text if the team has already answered. */
    @Transactional
    fun save(eventId: UUID, captainId: UUID?, taskId: UUID, text: String): Answer {
        val event = findEvent(eventId)
        // The lock makes saves of one team run one after another, so two first saves
        // of the same answer cannot both try to insert it.
        val team = requireApprovedTeam(captainId?.let { teamRepository.lockByEventIdAndCaptainId(eventId, it) })
        requireAnsweringOpen(event)
        requireTaskInEvent(eventId, taskId)

        val answer = answerRepository.findByTeamIdAndTaskId(team.id!!, taskId)?.copy(answer = text)
            ?: Answer(teamId = team.id, taskId = taskId, answer = text)
        return answerRepository.save(answer)
    }

    private fun findEvent(eventId: UUID): Event =
        eventRepository.findById(eventId)
            ?: throw EventNotFoundException("Event $eventId was not found.")

    private fun requireApprovedTeam(team: Team?): Team =
        team?.takeIf { it.status == TeamStatus.APPROVED }
            ?: throw ForbiddenOperationException("Only the captain of an approved team in this event can access its answers.")

    private fun requireAnsweringOpen(event: Event) {
        val today = LocalDate.now(EVENT_ZONE)
        if (event.status != EventStatus.PUBLISHED || today < event.startDate || today > event.endDate) {
            throw AnsweringClosedException("Answers can only be saved while the event is running.")
        }
    }

    private fun requireTaskInEvent(eventId: UUID, taskId: UUID) {
        val stage = taskRepository.findById(taskId)?.let { eventStageRepository.findById(it.stageId) }
        if (stage?.eventId != eventId) {
            throw TaskNotFoundException("Task $taskId was not found in event $eventId.")
        }
    }

    companion object {
        // Event dates are calendar days in Poland, while the server may run in UTC.
        private val EVENT_ZONE = ZoneId.of("Europe/Warsaw")
    }
}
