package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.exceptions.EventNameTakenException
import com.koalagroup.koala.domain.exceptions.EventNotFoundException
import com.koalagroup.koala.domain.exceptions.FieldValidationException
import com.koalagroup.koala.domain.repositories.EventRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class EventService(
    private val eventRepository: EventRepository
) {
    /** Creates a new event as PUBLISHED. [actorId] is the organiser creating it. */
    @Transactional
    fun create(actorId: UUID?, event: Event): Event {
        val name = event.name.trim()
        validateDates(event)
        if (eventRepository.existsByName(name)) throw nameTaken(name)

        return try {
            eventRepository.create(
                event.copy(
                    id = null,
                    name = name,
                    status = EventStatus.PUBLISHED,
                    createdBy = actorId
                )
            )
        } catch (ex: DataIntegrityViolationException) {
            // Another request created an event with the same name in the meantime.
            throw nameTaken(name)
        }
    }

    @Transactional(readOnly = true)
    fun getById(id: UUID): Event =
        eventRepository.findById(id) ?: throw EventNotFoundException("Event $id was not found.")

    @Transactional(readOnly = true)
    fun listPublished(): List<Event> =
        eventRepository.findByStatusOrderByStartDateAsc(EventStatus.PUBLISHED)

    private fun validateDates(event: Event) {
        val errors = mutableMapOf<String, String>()
        if (event.endDate.isBefore(event.startDate)) {
            errors["endDate"] = "End date cannot be before the start date."
        }
        // The deadline may fall after the start date: registration stays open during the first stage.
        if (event.registrationDeadline.toLocalDate().isAfter(event.endDate)) {
            errors["registrationDeadline"] = "Registration deadline cannot be after the end date."
        }
        if (errors.isNotEmpty()) throw FieldValidationException(errors)
    }

    private fun nameTaken(name: String) = EventNameTakenException("An event named '$name' already exists.")
}
