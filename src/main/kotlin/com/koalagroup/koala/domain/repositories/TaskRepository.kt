package com.koalagroup.koala.domain.repositories

import com.koalagroup.koala.domain.entities.Task
import java.util.UUID

interface TaskRepository {
    fun save(task: Task): Task
    fun saveAll(tasks: List<Task>): List<Task>
    fun findById(id: UUID): Task?
    fun findByStageIdInOrder(stageId: UUID): List<Task>
    fun findMaxSortOrderByStageId(stageId: UUID): Int?
    fun deleteById(id: UUID)
}
