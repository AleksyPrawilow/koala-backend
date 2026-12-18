package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.Task
import com.koalagroup.koala.domain.repositories.TaskRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresTaskJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class PostgresTaskRepository(
    private val taskJpaRepository: PostgresTaskJpaRepository
) : TaskRepository {
    @Transactional
    override fun save(task: Task): Task =
        taskJpaRepository.saveAndFlush(task.toEntity()).toDomain()

    @Transactional
    override fun saveAll(tasks: List<Task>): List<Task> =
        taskJpaRepository.saveAll(tasks.map { it.toEntity() }).map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Task? =
        taskJpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    @Transactional(readOnly = true)
    override fun findByStageIdInOrder(stageId: UUID): List<Task> =
        taskJpaRepository.findAllByStageIdOrderBySortOrderAscIdAsc(stageId).map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun findMaxSortOrderByStageId(stageId: UUID): Int? =
        taskJpaRepository.findMaxSortOrderByStageId(stageId)

    @Transactional
    override fun deleteById(id: UUID) {
        taskJpaRepository.deleteById(id)
        taskJpaRepository.flush()
    }
}
