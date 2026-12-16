package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Task
import java.util.UUID

interface TaskRepository {
    fun save(task: Task): Task
    fun findById(id: UUID): Task?
    fun findByStageIdInOrder(stageId: UUID): List<Task>
}
