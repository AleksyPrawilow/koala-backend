package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.Task
import com.koalagroup.koala.domain.entities.TeamStatus
import com.koalagroup.koala.domain.exceptions.EventNotFoundException
import com.koalagroup.koala.domain.exceptions.EventStageNotFoundException
import com.koalagroup.koala.domain.exceptions.FieldValidationException
import com.koalagroup.koala.domain.exceptions.ForbiddenOperationException
import com.koalagroup.koala.domain.exceptions.TaskHasAnswersException
import com.koalagroup.koala.domain.exceptions.TaskNotFoundException
import com.koalagroup.koala.domain.repositories.AnswerRepository
import com.koalagroup.koala.domain.repositories.EventRepository
import com.koalagroup.koala.domain.repositories.EventStageRepository
import com.koalagroup.koala.domain.repositories.TeamRepository
import com.koalagroup.koala.domain.repositories.TaskRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class TaskService(
    private val eventRepository: EventRepository,
    private val eventStageRepository: EventStageRepository,
    private val taskRepository: TaskRepository,
    private val answerRepository: AnswerRepository,
    private val teamRepository: TeamRepository
) {
    @Transactional
    fun create(
        eventId: UUID,
        stageId: UUID,
        actorId: UUID?,
        isAdmin: Boolean,
        title: String,
        description: String?,
        autoCheck: Boolean,
        expectedAnswer: String?
    ): Task {
        requireEventAccess(eventId, actorId, isAdmin)
        validateAutoCheck(autoCheck, expectedAnswer)
        val stage = eventStageRepository.lockById(stageId)
            ?.takeIf { it.eventId == eventId }
            ?: throw EventStageNotFoundException("Stage $stageId was not found in event $eventId.")

        val maxSortOrder = taskRepository.findMaxSortOrderByStageId(stage.id!!)
        if (maxSortOrder == Int.MAX_VALUE) {
            throw FieldValidationException(mapOf("sortOrder" to "No more task positions are available in this stage."))
        }

        return taskRepository.save(
            Task(
                stageId = stage.id,
                title = title.trim(),
                description = description?.trim()?.ifBlank { null },
                sortOrder = maxSortOrder?.plus(1) ?: 0,
                autoCheck = autoCheck,
                expectedAnswer = expectedAnswer
            )
        )
    }

    @Transactional(readOnly = true)
    fun listByEvent(eventId: UUID, actorId: UUID?, isAdmin: Boolean): List<Task> {
        requireEventAccess(eventId, actorId, isAdmin)
        return listEventTasks(eventId)
    }

    @Transactional(readOnly = true)
    fun listForParticipant(eventId: UUID, actorId: UUID?): List<Task> {
        requireParticipantAccess(eventId, actorId)
        return listEventTasks(eventId)
    }

    @Transactional(readOnly = true)
    fun getById(eventId: UUID, taskId: UUID, actorId: UUID?, isAdmin: Boolean): Task {
        requireEventAccess(eventId, actorId, isAdmin)
        return findTaskInEvent(eventId, taskId)
    }

    @Transactional(readOnly = true)
    fun getForParticipant(eventId: UUID, taskId: UUID, actorId: UUID?): Task {
        requireParticipantAccess(eventId, actorId)
        return findTaskInEvent(eventId, taskId)
    }

    @Transactional
    fun update(
        eventId: UUID,
        taskId: UUID,
        actorId: UUID?,
        isAdmin: Boolean,
        title: String,
        description: String?,
        autoCheck: Boolean,
        expectedAnswer: String?
    ): Task {
        requireEventAccess(eventId, actorId, isAdmin)
        validateAutoCheck(autoCheck, expectedAnswer)
        val existing = findTaskInEvent(eventId, taskId)
        return taskRepository.save(
            existing.copy(
                title = title.trim(),
                description = description?.trim()?.ifBlank { null },
                autoCheck = autoCheck,
                expectedAnswer = expectedAnswer
            )
        )
    }

    @Transactional
    fun delete(eventId: UUID, taskId: UUID, actorId: UUID?, isAdmin: Boolean) {
        requireEventAccess(eventId, actorId, isAdmin)
        findTaskInEvent(eventId, taskId)
        if (answerRepository.existsByTaskId(taskId)) {
            throw TaskHasAnswersException("Task $taskId cannot be deleted because it has submitted or draft answers.")
        }
        taskRepository.deleteById(taskId)
    }

    @Transactional
    fun reorder(
        eventId: UUID,
        stageId: UUID,
        orderedTaskIds: List<UUID>,
        actorId: UUID?,
        isAdmin: Boolean
    ): List<Task> {
        requireEventAccess(eventId, actorId, isAdmin)
        val stage = eventStageRepository.lockById(stageId)
            ?.takeIf { it.eventId == eventId }
            ?: throw EventStageNotFoundException("Stage $stageId was not found in event $eventId.")

        val tasks = taskRepository.findByStageIdInOrder(stage.id!!)
        val taskIds = tasks.map { it.id!! }
        if (orderedTaskIds.size != taskIds.size ||
            orderedTaskIds.toSet().size != orderedTaskIds.size ||
            orderedTaskIds.toSet() != taskIds.toSet()
        ) {
            throw FieldValidationException(
                mapOf("taskIds" to "Provide each task in this stage exactly once.")
            )
        }

        val tasksById = tasks.associateBy { it.id!! }
        taskRepository.saveAll(
            orderedTaskIds.mapIndexed { index, id ->
                tasksById.getValue(id).copy(sortOrder = index)
            }
        )
        return taskRepository.findByStageIdInOrder(stage.id)
    }

    private fun findTaskInEvent(eventId: UUID, taskId: UUID): Task {
        val task = taskRepository.findById(taskId)
            ?: throw TaskNotFoundException("Task $taskId was not found in event $eventId.")
        val stage = eventStageRepository.findById(task.stageId)
        if (stage?.eventId != eventId) {
            throw TaskNotFoundException("Task $taskId was not found in event $eventId.")
        }
        return task
    }

    private fun listEventTasks(eventId: UUID): List<Task> =
        eventStageRepository.findByEventIdInOrder(eventId)
            .flatMap { taskRepository.findByStageIdInOrder(it.id!!) }

    private fun requireParticipantAccess(eventId: UUID, actorId: UUID?) {
        if (eventRepository.findById(eventId) == null) {
            throw EventNotFoundException("Event $eventId was not found.")
        }
        if (actorId == null ||
            !teamRepository.existsByEventIdAndCaptainIdAndStatus(eventId, actorId, TeamStatus.APPROVED)
        ) {
            throw ForbiddenOperationException("Only the captain of an approved team in this event can view its tasks.")
        }
    }

    private fun requireEventAccess(eventId: UUID, actorId: UUID?, isAdmin: Boolean) {
        val event = eventRepository.findById(eventId)
            ?: throw EventNotFoundException("Event $eventId was not found.")
        if (!isAdmin && (actorId == null || event.createdBy != actorId)) {
            throw ForbiddenOperationException("Only the event organiser can manage its tasks.")
        }
    }

    private fun validateAutoCheck(autoCheck: Boolean, expectedAnswer: String?) {
        if (autoCheck && expectedAnswer.isNullOrBlank()) {
            throw FieldValidationException(
                mapOf("expectedAnswer" to "An expected answer is required when auto-check is enabled.")
            )
        }
    }
}
