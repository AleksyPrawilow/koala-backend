package com.koalagroup.koala.domain.entities

enum class EventStatus {
    /** Being prepared by the organisers - the default for every new event. */
    DRAFT,

    /** Visible to participants; teams can register until the registration deadline. */
    PUBLISHED,

    /** The event has ended. */
    FINISHED,

    /** Kept only for history. */
    ARCHIVED
}
