package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Answer
import java.util.UUID

interface AnswerRepository {
    fun save(answer: Answer): Answer
    fun findById(id: UUID): Answer?
    fun findByTeamIdAndTaskId(teamId: UUID, taskId: UUID): Answer?
    fun findByTeamId(teamId: UUID): List<Answer>
    fun existsByTaskId(taskId: UUID): Boolean
}
