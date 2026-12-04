package com.koalagroup.koala.api.dto

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.ParticipantCategory
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.OffsetDateTime

/** Fields are nullable so that a missing value is reported per field (400 "fields") instead of as malformed JSON. */
data class CreateEventDto(
    @field:NotBlank(message = "Name is required.")
    @field:Size(max = 255, message = "Name cannot exceed 255 characters.")
    @field:Schema(description = "Event name, unique (case-insensitive), up to 255 characters.", example = "Koala 2026 - SP")
    var name: String?,

    @field:Size(max = 5000, message = "Description cannot exceed 5000 characters.")
    @field:Schema(description = "Optional description shown to participants.", example = "Konkurs matematyczno-informatyczny dla drużyn.")
    var description: String? = null,

    @field:NotNull(message = "Participant category is required.")
    @field:Schema(description = "Who can take part: PRIMARY (primary schools) or SECONDARY (secondary schools).", example = "PRIMARY")
    var participantCategory: ParticipantCategory?,

    @field:NotNull(message = "Maximum number of teams is required.")
    @field:Min(value = 1, message = "Maximum number of teams must be at least 1.")
    @field:Max(value = 10000, message = "Maximum number of teams cannot exceed 10000.")
    @field:Schema(description = "Maximum number of teams that can register.", example = "30")
    var maxTeams: Int?,

    @field:Size(max = 5000, message = "Notes for participants cannot exceed 5000 characters.")
    @field:Schema(description = "Optional notes for participants.", example = "Prosimy o zabranie legitymacji szkolnych.")
    var participantNotes: String? = null,

    @field:NotNull(message = "Start date is required.")
    @field:Schema(description = "First day of the event.", example = "2026-03-01")
    var startDate: LocalDate?,

    @field:NotNull(message = "End date is required.")
    @field:Schema(description = "Last day of the event, not before the start date.", example = "2026-06-15")
    var endDate: LocalDate?,

    @field:NotNull(message = "Registration deadline is required.")
    @field:Schema(
        description = "Moment team registration closes, with a time zone offset. May be after the start date, but not after the end date.",
        example = "2026-03-07T23:59:00+01:00"
    )
    var registrationDeadline: OffsetDateTime?
)

/** Call only after bean validation has passed. Blank optional texts are stored as null. */
fun CreateEventDto.toEvent(): Event {
    return Event(
        name = name!!,
        description = description?.trim()?.ifEmpty { null },
        participantCategory = participantCategory!!,
        maxTeams = maxTeams!!,
        participantNotes = participantNotes?.trim()?.ifEmpty { null },
        startDate = startDate!!,
        endDate = endDate!!,
        registrationDeadline = registrationDeadline!!
    )
}
