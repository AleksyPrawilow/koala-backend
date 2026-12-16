package com.koalagroup.koala.infrastructure.database.postgres.repositories

import com.koalagroup.koala.domain.entities.Answer
import com.koalagroup.koala.domain.repositories.AnswerRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresAnswerJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toDomain
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class PostgresAnswerRepository(
    private val answerJpaRepository: PostgresAnswerJpaRepository
) : AnswerRepository {
    @Transactional
    override fun save(answer: Answer): Answer =
        answerJpaRepository.saveAndFlush(answer.toEntity()).toDomain()

    @Transactional(readOnly = true)
    override fun findById(id: UUID): Answer? =
        answerJpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    @Transactional(readOnly = true)
    override fun findByTeamIdAndTaskId(teamId: UUID, taskId: UUID): Answer? =
        answerJpaRepository.findByTeamIdAndTaskId(teamId, taskId)?.toDomain()

    @Transactional(readOnly = true)
    override fun findByTeamId(teamId: UUID): List<Answer> =
        answerJpaRepository.findAllByTeamIdOrderByCreatedAtAscIdAsc(teamId).map { it.toDomain() }

    @Transactional(readOnly = true)
    override fun existsByTaskId(taskId: UUID): Boolean =
        answerJpaRepository.existsByTaskId(taskId)
}
