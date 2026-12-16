package com.koalagroup.koala

import com.koalagroup.koala.domain.entities.EventStage
import com.koalagroup.koala.domain.repositories.EventStageRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.getBean
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class TasksControllerTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var eventStageRepository: EventStageRepository

    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean<FilterChainProxy>())
            .build()
    }

    private fun seedUser(role: String = "ORGANISER"): UUID {
        val userId = UUID.randomUUID()
        val roleId = jdbc.queryForObject("SELECT id FROM roles WHERE name = ?", Long::class.java, role)!!
        jdbc.update(
            """
            INSERT INTO users (id, email, first_name, last_name, password_salt, password_hash, role_id)
            VALUES (?, ?, 'Test', 'User', '-', 'hash', ?)
            """.trimIndent(),
            userId,
            "$userId@example.com",
            roleId
        )
        return userId
    }

    private fun seedEvent(ownerId: UUID): UUID {
        val eventId = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO events (id, name, participant_category, max_teams, start_date, end_date, registration_deadline, created_by)
            VALUES (?, ?, 'PRIMARY', 10, CURRENT_DATE, CURRENT_DATE + 1, ?, ?)
            """.trimIndent(),
            eventId,
            "Event $eventId",
            Timestamp.from(Instant.now()),
            ownerId
        )
        return eventId
    }

    private fun seedStage(eventId: UUID): UUID =
        eventStageRepository.save(
            EventStage(eventId = eventId, name = "Stage", sortOrder = 0)
        ).id!!

    private fun createTask(
        eventId: UUID,
        stageId: UUID,
        actorId: UUID,
        title: String,
        role: String = "ORGANISER",
        expectedAnswer: String? = null,
        autoCheck: Boolean = false
    ) = mockMvc.perform(
        post("/api/events/{eventId}/tasks", eventId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {
                  "stageId": "$stageId",
                  "title": "$title",
                  "autoCheck": $autoCheck,
                  "expectedAnswer": ${expectedAnswer?.let { "\"$it\"" } ?: "null"}
                }
                """.trimIndent()
            )
            .with(user(actorId.toString()).roles(role))
            .with(csrf())
    )

    private fun taskIds(body: String): List<UUID> =
        Regex("\"id\":\"([^\"]+)\"").findAll(body).map { UUID.fromString(it.groupValues[1]) }.toList()

    @Test
    fun `organiser can create list read update reorder and delete tasks`() {
        val ownerId = seedUser()
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)

        val firstCreated = createTask(eventId, stageId, ownerId, "First", expectedAnswer = "answer", autoCheck = true)
            .andReturn()
        assertEquals(HttpStatus.CREATED.value(), firstCreated.response.status)
        assertTrue(firstCreated.response.getHeader("Location")!!.endsWith("/api/events/$eventId/tasks/" + taskIds(firstCreated.response.contentAsString).single()))
        assertTrue(firstCreated.response.contentAsString.contains("\"sortOrder\":0"))
        assertTrue(firstCreated.response.contentAsString.contains("\"autoCheck\":true"))

        val secondCreated = createTask(eventId, stageId, ownerId, "Second").andReturn()
        assertEquals(HttpStatus.CREATED.value(), secondCreated.response.status)
        val ids = listOf(
            taskIds(firstCreated.response.contentAsString).single(),
            taskIds(secondCreated.response.contentAsString).single()
        )

        val listed = mockMvc.perform(
            get("/api/events/{eventId}/tasks", eventId).with(user(ownerId.toString()).roles("ORGANISER"))
        ).andReturn()
        assertEquals(HttpStatus.OK.value(), listed.response.status)
        assertEquals(ids, taskIds(listed.response.contentAsString))

        val reordered = mockMvc.perform(
            put("/api/events/{eventId}/stages/{stageId}/tasks/order", eventId, stageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"taskIds":["${ids[1]}","${ids[0]}"]}""")
                .with(user(ownerId.toString()).roles("ORGANISER"))
                .with(csrf())
        ).andReturn()
        assertEquals(HttpStatus.OK.value(), reordered.response.status)
        assertEquals(ids.reversed(), taskIds(reordered.response.contentAsString))

        val read = mockMvc.perform(
            get("/api/events/{eventId}/tasks/{taskId}", eventId, ids[1])
                .with(user(ownerId.toString()).roles("ORGANISER"))
        ).andReturn()
        assertEquals(HttpStatus.OK.value(), read.response.status)
        assertTrue(read.response.contentAsString.contains("\"title\":\"Second\""))

        val updated = mockMvc.perform(
            put("/api/events/{eventId}/tasks/{taskId}", eventId, ids[1])
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"Updated","description":"Details","autoCheck":false}""")
                .with(user(ownerId.toString()).roles("ORGANISER"))
                .with(csrf())
        ).andReturn()
        assertEquals(HttpStatus.OK.value(), updated.response.status)
        assertTrue(updated.response.contentAsString.contains("\"title\":\"Updated\""))

        val deleted = mockMvc.perform(
            delete("/api/events/{eventId}/tasks/{taskId}", eventId, ids[1])
                .with(user(ownerId.toString()).roles("ORGANISER"))
                .with(csrf())
        ).andReturn()
        assertEquals(HttpStatus.NO_CONTENT.value(), deleted.response.status)
        assertEquals(1, taskIds(mockMvc.perform(
            get("/api/events/{eventId}/tasks", eventId).with(user(ownerId.toString()).roles("ORGANISER"))
        ).andReturn().response.contentAsString).size)
    }

    @Test
    fun `only the event organiser or administrator can manage tasks`() {
        val ownerId = seedUser()
        val otherOrganiserId = seedUser()
        val userId = seedUser("USER")
        val adminId = seedUser("ADMIN")
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)
        val taskId = taskIds(createTask(eventId, stageId, ownerId, "Task").andReturn().response.contentAsString).single()

        val otherOrganiser = mockMvc.perform(
            get("/api/events/{eventId}/tasks/{taskId}", eventId, taskId)
                .with(user(otherOrganiserId.toString()).roles("ORGANISER"))
        ).andReturn()
        val regularUser = mockMvc.perform(
            get("/api/events/{eventId}/tasks/{taskId}", eventId, taskId)
                .with(user(userId.toString()).roles("USER"))
        ).andReturn()
        val admin = mockMvc.perform(
            get("/api/events/{eventId}/tasks/{taskId}", eventId, taskId)
                .with(user(adminId.toString()).roles("ADMIN"))
        ).andReturn()

        assertEquals(HttpStatus.FORBIDDEN.value(), otherOrganiser.response.status)
        assertEquals(HttpStatus.FORBIDDEN.value(), regularUser.response.status)
        assertEquals(HttpStatus.OK.value(), admin.response.status)
    }

    @Test
    fun `approved team captain can view tasks without expected answers`() {
        val ownerId = seedUser()
        val captainId = seedUser("USER")
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)
        val taskId = taskIds(
            createTask(
                eventId,
                stageId,
                ownerId,
                "Visible task",
                expectedAnswer = "secret answer",
                autoCheck = true
            ).andReturn().response.contentAsString
        ).single()
        jdbc.update(
            """
            INSERT INTO teams (id, event_id, school_id, name, captain_id, status)
            VALUES (?, ?, ?, 'Approved team', ?, 'APPROVED')
            """.trimIndent(),
            UUID.randomUUID(),
            eventId,
            UUID.randomUUID(),
            captainId
        )

        val participantList = mockMvc.perform(
            get("/api/events/{eventId}/tasks", eventId)
                .with(user(captainId.toString()).roles("USER"))
        ).andReturn()
        val participantItem = mockMvc.perform(
            get("/api/events/{eventId}/tasks/{taskId}", eventId, taskId)
                .with(user(captainId.toString()).roles("USER"))
        ).andReturn()
        val participantCreate = createTask(eventId, stageId, captainId, "Participant-created task", role = "USER").andReturn()
        val organiserList = mockMvc.perform(
            get("/api/events/{eventId}/tasks", eventId)
                .with(user(ownerId.toString()).roles("ORGANISER"))
        ).andReturn()

        assertEquals(HttpStatus.OK.value(), participantList.response.status)
        assertTrue(participantList.response.contentAsString.contains("\"title\":\"Visible task\""))
        assertTrue(participantList.response.contentAsString.contains("\"autoCheck\":true"))
        assertTrue(!participantList.response.contentAsString.contains("expectedAnswer"))
        assertTrue(!participantList.response.contentAsString.contains("secret answer"))
        assertEquals(HttpStatus.OK.value(), participantItem.response.status)
        assertTrue(!participantItem.response.contentAsString.contains("expectedAnswer"))
        assertEquals(HttpStatus.FORBIDDEN.value(), participantCreate.response.status)
        assertTrue(organiserList.response.contentAsString.contains("\"expectedAnswer\":\"secret answer\""))
    }

    @Test
    fun `captain of pending or unrelated team cannot view event tasks`() {
        val ownerId = seedUser()
        val captainId = seedUser("USER")
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)
        createTask(eventId, stageId, ownerId, "Task")
        jdbc.update(
            """
            INSERT INTO teams (id, event_id, school_id, name, captain_id, status)
            VALUES (?, ?, ?, 'Pending team', ?, 'PENDING')
            """.trimIndent(),
            UUID.randomUUID(),
            eventId,
            UUID.randomUUID(),
            captainId
        )

        val response = mockMvc.perform(
            get("/api/events/{eventId}/tasks", eventId)
                .with(user(captainId.toString()).roles("USER"))
        ).andReturn()

        assertEquals(HttpStatus.FORBIDDEN.value(), response.response.status)
    }

    @Test
    fun `invalid stage auto-check and order are rejected`() {
        val ownerId = seedUser()
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)
        val otherEventId = seedEvent(ownerId)
        val otherStageId = seedStage(otherEventId)

        val wrongStage = createTask(eventId, otherStageId, ownerId, "Wrong stage").andReturn()
        val missingExpectedAnswer = createTask(eventId, stageId, ownerId, "Missing answer", autoCheck = true).andReturn()
        val validTask = createTask(eventId, stageId, ownerId, "Valid task").andReturn()
        val taskId = taskIds(validTask.response.contentAsString).single()
        val invalidOrder = mockMvc.perform(
            put("/api/events/{eventId}/stages/{stageId}/tasks/order", eventId, stageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"taskIds":["$taskId","$taskId"]}""")
                .with(user(ownerId.toString()).roles("ORGANISER"))
                .with(csrf())
        ).andReturn()

        assertEquals(HttpStatus.NOT_FOUND.value(), wrongStage.response.status)
        assertEquals(HttpStatus.BAD_REQUEST.value(), missingExpectedAnswer.response.status)
        assertEquals(HttpStatus.BAD_REQUEST.value(), invalidOrder.response.status)
    }

    @Test
    fun `task with answers cannot be deleted`() {
        val ownerId = seedUser()
        val eventId = seedEvent(ownerId)
        val stageId = seedStage(eventId)
        val taskId = taskIds(createTask(eventId, stageId, ownerId, "Task").andReturn().response.contentAsString).single()
        val teamId = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO teams (id, event_id, school_id, name, captain_id)
            VALUES (?, ?, ?, 'Team', ?)
            """.trimIndent(),
            teamId,
            eventId,
            UUID.randomUUID(),
            ownerId
        )
        jdbc.update(
            "INSERT INTO answers (id, team_id, task_id) VALUES (?, ?, ?)",
            UUID.randomUUID(),
            teamId,
            taskId
        )

        val deleted = mockMvc.perform(
            delete("/api/events/{eventId}/tasks/{taskId}", eventId, taskId)
                .with(user(ownerId.toString()).roles("ORGANISER"))
                .with(csrf())
        ).andReturn()

        assertEquals(HttpStatus.CONFLICT.value(), deleted.response.status)
    }
}
