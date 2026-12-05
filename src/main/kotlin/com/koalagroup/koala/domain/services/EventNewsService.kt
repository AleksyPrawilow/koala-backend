package com.koalagroup.koala.domain.services

import com.koalagroup.koala.domain.entities.EventNews
import com.koalagroup.koala.domain.exceptions.EventNewsNotFoundException
import com.koalagroup.koala.domain.repositories.EventNewsRepository
import org.springframework.stereotype.Service

@Service
class EventNewsService(
    private val eventNewsRepository: EventNewsRepository
) {
    fun getAll(): List<EventNews> = eventNewsRepository.findAll()

    fun getById(id: Long): EventNews =
        eventNewsRepository.findById(id) ?: throw EventNewsNotFoundException(id)

    fun create(title: String, content: String): EventNews =
        eventNewsRepository.save(EventNews(title = title, content = content))

    fun update(id: Long, title: String, content: String): EventNews {
        return eventNewsRepository.save(getById(id).copy(title = title, content = content))
    }

    fun delete(id: Long) {
        getById(id)
        eventNewsRepository.deleteById(id)
    }
}
