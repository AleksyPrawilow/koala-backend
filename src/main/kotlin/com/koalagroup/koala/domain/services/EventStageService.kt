package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStage
import com.koalagroup.koala.domain.exceptions.EventNotFoundException
import com.koalagroup.koala.domain.exceptions.EventStageNotFoundException
import com.koalagroup.koala.domain.exceptions.FieldValidationException
import com.koalagroup.koala.domain.exceptions.ForbiddenOperationException
import com.koalagroup.koala.domain.exceptions.TaskHasAnswersException
import com.koalagroup.koala.domain.repositories.AnswerRepository
import com.koalagroup.koala.domain.repositories.EventRepository
import com.koalagroup.koala.domain.repositories.EventStageRepository
import com.koalagroup.koala.domain.repositories.TaskRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class EventStageService(
    private val eventRepository: EventRepository,
    private val eventStageRepository: EventStageRepository,
    private val taskRepository: TaskRepository,
    private val answerRepository: AnswerRepository
) {
    @Transactional(readOnly = true)
    fun listByEvent(eventId: UUID, actorId: UUID?, isAdmin: Boolean): List<EventStage> {
        requireAccess(eventRepository.findById(eventId), eventId, actorId, isAdmin)
        return eventStageRepository.findByEventIdInOrder(eventId)
    }

    /** Adds a stage after the existing ones. */
    @Transactional
    fun create(eventId: UUID, actorId: UUID?, isAdmin: Boolean, name: String): EventStage {
        // Two changes made at the same time would otherwise give two stages the same position.
        requireAccess(eventRepository.lockById(eventId), eventId, actorId, isAdmin)
        val lastStage = eventStageRepository.findByEventIdInOrder(eventId).lastOrNull()
        return eventStageRepository.save(
            EventStage(
                eventId = eventId,
                name = name.trim(),
                sortOrder = lastStage?.sortOrder?.plus(1) ?: 0
            )
        )
    }

    /** Sets the order of stages. The list must contain every stage of the event exactly once. */
    @Transactional
    fun reorder(eventId: UUID, actorId: UUID?, isAdmin: Boolean, orderedStageIds: List<UUID>): List<EventStage> {
        requireAccess(eventRepository.lockById(eventId), eventId, actorId, isAdmin)
        val stagesById = eventStageRepository.findByEventIdInOrder(eventId).associateBy { it.id!! }
        if (orderedStageIds.size != stagesById.size || orderedStageIds.toSet() != stagesById.keys) {
            throw FieldValidationException(mapOf("stageIds" to "Provide each stage in this event exactly once."))
        }

        eventStageRepository.saveAll(
            orderedStageIds.mapIndexed { index, id -> stagesById.getValue(id).copy(sortOrder = index) }
        )
        return eventStageRepository.findByEventIdInOrder(eventId)
    }

    /** Renames an existing stage in the event. */
    @Transactional
    fun update(eventId: UUID, stageId: UUID, actorId: UUID?, isAdmin: Boolean, name: String): EventStage {
        requireAccess(eventRepository.findById(eventId), eventId, actorId, isAdmin)
        val stage = eventStageRepository.lockById(stageId)
            ?.takeIf { it.eventId == eventId }
            ?: throw EventStageNotFoundException("Stage $stageId was not found in event $eventId.")

        return eventStageRepository.save(stage.copy(name = name.trim()))
    }

    /** Deletes a stage and its tasks when none of them has any submitted answers. */
    @Transactional
    fun delete(eventId: UUID, stageId: UUID, actorId: UUID?, isAdmin: Boolean) {
        requireAccess(eventRepository.lockById(eventId), eventId, actorId, isAdmin)
        val stage = eventStageRepository.lockById(stageId)
            ?.takeIf { it.eventId == eventId }
            ?: throw EventStageNotFoundException("Stage $stageId was not found in event $eventId.")

        val stageTasks = taskRepository.findByStageIdInOrder(stage.id!!)
        if (stageTasks.any { answerRepository.existsByTaskId(it.id!!) }) {
            throw TaskHasAnswersException(
                "Stage $stageId cannot be deleted because one of its tasks has submitted answers."
            )
        }

        stageTasks.forEach { taskRepository.deleteById(it.id!!) }
        eventStageRepository.deleteById(stage.id)
    }

    private fun requireAccess(event: Event?, eventId: UUID, actorId: UUID?, isAdmin: Boolean) {
        if (event == null) {
            throw EventNotFoundException("Event $eventId was not found.")
        }
        if (!isAdmin && (actorId == null || event.createdBy != actorId)) {
            throw ForbiddenOperationException("Only the event organiser can manage its stages.")
        }
    }
}
