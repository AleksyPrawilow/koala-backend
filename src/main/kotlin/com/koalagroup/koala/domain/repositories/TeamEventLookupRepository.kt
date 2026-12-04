package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.TeamEventSummary
import java.util.UUID

interface TeamEventLookupRepository {
    fun findById(eventId: UUID): TeamEventSummary?
}
