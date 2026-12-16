package com.koalagroup.koala

import com.koalagroup.koala.domain.entities.Answer
import com.koalagroup.koala.domain.entities.AnswerStatus
import com.koalagroup.koala.domain.entities.EventStage
import com.koalagroup.koala.domain.entities.Task
import com.koalagroup.koala.domain.repositories.AnswerRepository
import com.koalagroup.koala.domain.repositories.EventStageRepository
import com.koalagroup.koala.domain.repositories.TaskRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class EventStagesTasksAnswersPersistenceTests {

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var eventStageRepository: EventStageRepository

    @Autowired
    lateinit var taskRepository: TaskRepository

    @Autowired
    lateinit var answerRepository: AnswerRepository

    private lateinit var eventId: UUID
    private lateinit var teamId: UUID

    @BeforeEach
    fun setUp() {
        eventId = UUID.randomUUID()
        teamId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val roleId = jdbc.queryForObject(
            "SELECT id FROM roles WHERE name = ?",
            Long::class.java,
            "USER"
        )!!

        jdbc.update(
            """
            INSERT INTO users (id, email, first_name, last_name, password_salt, password_hash, role_id)
            VALUES (?, ?, 'Test', 'User', '-', 'hash', ?)
            """.trimIndent(),
            userId,
            "$userId@example.com",
            roleId
        )
        jdbc.update(
            """
            INSERT INTO events (id, name, participant_category, max_teams, start_date, end_date, registration_deadline)
            VALUES (?, ?, 'PRIMARY', 10, CURRENT_DATE, CURRENT_DATE + 1, ?)
            """.trimIndent(),
            eventId,
            "Event $eventId",
            Timestamp.from(Instant.now())
        )
        jdbc.update(
            """
            INSERT INTO teams (id, event_id, school_id, name, captain_id)
            VALUES (?, ?, ?, 'Test team', ?)
            """.trimIndent(),
            teamId,
            eventId,
            UUID.randomUUID(),
            userId
        )
    }

    @Test
    fun `stages and tasks are returned in their configured order and answers round trip`() {
        val laterStage = eventStageRepository.save(EventStage(eventId = eventId, name = "Later", sortOrder = 20))
        val earlierStage = eventStageRepository.save(EventStage(eventId = eventId, name = "Earlier", sortOrder = 10))

        assertEquals(
            listOf(earlierStage.id, laterStage.id),
            eventStageRepository.findByEventIdInOrder(eventId).map { it.id }
        )

        val taskA = taskRepository.save(Task(stageId = laterStage.id!!, title = "A", sortOrder = 30))
        val taskB = taskRepository.save(Task(stageId = laterStage.id, title = "B", sortOrder = 10))
        val taskC = taskRepository.save(Task(stageId = laterStage.id, title = "C", sortOrder = 20))

        assertEquals(
            listOf(taskB.id, taskC.id, taskA.id),
            taskRepository.findByStageIdInOrder(laterStage.id).map { it.id }
        )

        val savedAnswer = answerRepository.save(
            Answer(
                teamId = teamId,
                taskId = taskA.id!!,
                answer = "A team's response",
                status = AnswerStatus.DRAFT
            )
        )
        assertNotNull(savedAnswer.createdAt)
        assertNotNull(savedAnswer.lastUpdatedAt)
        assertEquals(savedAnswer, answerRepository.findByTeamIdAndTaskId(teamId, taskA.id))
    }

    @Test
    fun `autocheck tasks require an expected answer`() {
        val stage = eventStageRepository.save(EventStage(eventId = eventId, name = "Stage", sortOrder = 0))

        assertFailsWith<DataIntegrityViolationException> {
            taskRepository.save(
                Task(
                    stageId = stage.id!!,
                    title = "Autochecked task",
                    sortOrder = 0,
                    autoCheck = true
                )
            )
        }
    }

    @Test
    fun `a team can have only one answer per task`() {
        val stage = eventStageRepository.save(EventStage(eventId = eventId, name = "Stage", sortOrder = 0))
        val task = taskRepository.save(Task(stageId = stage.id!!, title = "Task", sortOrder = 0))
        answerRepository.save(Answer(teamId = teamId, taskId = task.id!!))

        assertFailsWith<DataIntegrityViolationException> {
            answerRepository.save(Answer(teamId = teamId, taskId = task.id))
        }
    }
}
