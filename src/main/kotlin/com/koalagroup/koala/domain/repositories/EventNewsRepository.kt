package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.EventNews

interface EventNewsRepository {
    fun findAll(): List<EventNews>
    fun findById(id: Long): EventNews?
    fun save(eventNews: EventNews): EventNews
    fun deleteById(id: Long)
}
