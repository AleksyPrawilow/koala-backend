package com.koalagroup.koala

import com.koalagroup.koala.domain.repositories.EventStageRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.getBean
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class EventStagesControllerTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var eventStageRepository: EventStageRepository

    private lateinit var mockMvc: MockMvc
    private lateinit var ownerId: UUID

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean<FilterChainProxy>())
            .build()
        ownerId = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO users (id, email, first_name, last_name, password_salt, password_hash, role_id)
            VALUES (?, ?, 'Test', 'Organiser', '-', 'hash', (SELECT id FROM roles WHERE name = 'ORGANISER'))
            """.trimIndent(),
            ownerId, "$ownerId@example.com"
        )
    }

    private fun seedEvent(): UUID {
        val id = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO events (id, name, participant_category, max_teams, start_date, end_date, registration_deadline, created_by)
            VALUES (?, ?, 'PRIMARY', 10, CURRENT_DATE, CURRENT_DATE + 1, now(), ?)
            """.trimIndent(),
            id, "Event $id", ownerId
        )
        return id
    }

    private fun perform(request: MockHttpServletRequestBuilder, role: String, actorId: UUID): MockHttpServletResponse =
        mockMvc.perform(request.with(user(actorId.toString()).roles(role)).with(csrf())).andReturn().response

    private fun list(eventId: UUID, role: String = "ORGANISER", actorId: UUID = ownerId) =
        perform(get("/api/events/{eventId}/stages", eventId), role, actorId)

    private fun create(eventId: UUID, body: String, role: String = "ORGANISER", actorId: UUID = ownerId) =
        perform(
            post("/api/events/{eventId}/stages", eventId).contentType(MediaType.APPLICATION_JSON).content(body),
            role,
            actorId
        )

    private fun reorder(
        eventId: UUID,
        stageIds: List<UUID>,
        role: String = "ORGANISER",
        actorId: UUID = ownerId
    ) =
        perform(
            put("/api/events/{eventId}/stages/order", eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"stageIds":[${stageIds.joinToString { "\"$it\"" }}]}"""),
            role,
            actorId
        )

    private fun stages(eventId: UUID) = eventStageRepository.findByEventIdInOrder(eventId)

    @Test
    fun `stages are added at the end and can be reordered`() {
        val eventId = seedEvent()
        assertEquals("[]", list(eventId).contentAsString)

        val first = create(eventId, """{"name":"  First  "}""")
        create(eventId, """{"name":"Second"}""")
        create(eventId, """{"name":"Third"}""")

        assertEquals(201, first.status)
        assertTrue(first.contentAsString.contains("\"name\":\"First\""))
        assertEquals(listOf("First", "Second", "Third"), stages(eventId).map { it.name })

        val reordered = reorder(eventId, stages(eventId).map { it.id!! }.reversed())

        assertEquals(200, reordered.status)
        assertEquals(listOf("Third", "Second", "First"), stages(eventId).map { it.name })
        assertEquals(reordered.contentAsString, list(eventId).contentAsString)
    }

    @Test
    fun `order must contain every stage of this event exactly once`() {
        val eventId = seedEvent()
        val otherEventId = seedEvent()
        create(eventId, """{"name":"First"}""")
        create(eventId, """{"name":"Second"}""")
        create(otherEventId, """{"name":"Other"}""")
        val (first, second) = stages(eventId).map { it.id!! }
        val other = stages(otherEventId).single().id!!

        for (ids in listOf(listOf(first), listOf(first, first), listOf(first, other), listOf(first, second, second))) {
            assertEquals(400, reorder(eventId, ids).status)
        }
        assertEquals(listOf("First", "Second"), stages(eventId).map { it.name })
    }

    @Test
    fun `invalid name and unknown event are rejected`() {
        val eventId = seedEvent()

        assertEquals(400, create(eventId, "{}").status)
        assertEquals(400, create(eventId, """{"name":"  "}""").status)
        assertEquals(400, create(eventId, """{"name":"${"x".repeat(256)}"}""").status)
        assertEquals(404, create(UUID.randomUUID(), """{"name":"Stage"}""").status)
        assertEquals(404, list(UUID.randomUUID()).status)
        assertEquals(404, reorder(UUID.randomUUID(), emptyList()).status)
    }

    @Test
    fun `administrator can manage stages of any event`() {
        val eventId = seedEvent()
        val adminId = UUID.randomUUID()

        assertEquals(201, create(eventId, """{"name":"Stage"}""", "ADMIN", adminId).status)
        assertEquals(200, list(eventId, "ADMIN", adminId).status)
        assertEquals(200, reorder(eventId, stages(eventId).map { it.id!! }, "ADMIN", adminId).status)
    }

    @Test
    fun `other organisers participants and anonymous users are rejected`() {
        val eventId = seedEvent()
        create(eventId, """{"name":"Stage"}""")
        val stageIds = stages(eventId).map { it.id!! }

        for (role in listOf("ORGANISER", "USER")) {
            val actorId = UUID.randomUUID()
            assertEquals(403, list(eventId, role, actorId).status)
            assertEquals(403, create(eventId, """{"name":"Other"}""", role, actorId).status)
            assertEquals(403, reorder(eventId, stageIds, role, actorId).status)
        }
        assertEquals(401, mockMvc.perform(get("/api/events/{eventId}/stages", eventId)).andReturn().response.status)
        assertEquals(1, stages(eventId).size)
    }

    private fun deleteStage(eventId: UUID, stageId: UUID, role: String = "ORGANISER", actorId: UUID = ownerId) =
        perform(delete("/api/events/{eventId}/stages/{stageId}", eventId, stageId), role, actorId)

    private fun updateStage(
        eventId: UUID,
        stageId: UUID,
        body: String,
        role: String = "ORGANISER",
        actorId: UUID = ownerId
    ) =
        perform(
            put("/api/events/{eventId}/stages/{stageId}", eventId, stageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
            role,
            actorId
        )

    @Test
    fun `organiser and administrator can rename a stage and invalid updates are rejected`() {
        val eventId = seedEvent()
        val otherEventId = seedEvent()
        create(eventId, """{"name":"Initial"}""")
        create(otherEventId, """{"name":"Other"}""")
        val stageId = stages(eventId).single().id!!
        val otherStageId = stages(otherEventId).single().id!!

        val renamed = updateStage(eventId, stageId, """{"name":"  Renamed Stage  "}""")
        assertEquals(200, renamed.status)
        assertTrue(renamed.contentAsString.contains("\"name\":\"Renamed Stage\""))
        assertEquals("Renamed Stage", stages(eventId).single().name)

        assertEquals(200, updateStage(eventId, stageId, """{"name":"Admin Stage"}""", "ADMIN", UUID.randomUUID()).status)
        assertEquals("Admin Stage", stages(eventId).single().name)

        assertEquals(400, updateStage(eventId, stageId, "{}").status)
        assertEquals(400, updateStage(eventId, stageId, """{"name":"  "}""").status)
        assertEquals(400, updateStage(eventId, stageId, """{"name":"${"x".repeat(256)}"}""").status)
        assertEquals(404, updateStage(eventId, UUID.randomUUID(), """{"name":"Nope"}""").status)
        assertEquals(404, updateStage(eventId, otherStageId, """{"name":"Cross"}""").status)
        assertEquals(403, updateStage(eventId, stageId, """{"name":"Nope"}""", "ORGANISER", UUID.randomUUID()).status)
        assertEquals(403, updateStage(eventId, stageId, """{"name":"Nope"}""", "USER", UUID.randomUUID()).status)
        assertEquals(
            401,
            mockMvc.perform(
                put("/api/events/{eventId}/stages/{stageId}", eventId, stageId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"name":"Anon"}""")
                    .with(csrf())
            ).andReturn().response.status
        )
    }

    @Test
    fun `organiser can delete a stage along with its tasks`() {
        val eventId = seedEvent()
        create(eventId, """{"name":"First"}""")
        create(eventId, """{"name":"Second"}""")
        val (firstStageId, secondStageId) = stages(eventId).map { it.id!! }
        val taskId = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO tasks (id, stage_id, title, sort_order) VALUES (?, ?, 'Task 1', 0)",
            taskId, firstStageId
        )

        assertEquals(204, deleteStage(eventId, firstStageId).status)
        assertEquals(listOf(secondStageId), stages(eventId).map { it.id })
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM tasks WHERE id = ?", Int::class.java, taskId))
    }

    @Test
    fun `stage with answered task cannot be deleted`() {
        val eventId = seedEvent()
        create(eventId, """{"name":"Stage"}""")
        val stageId = stages(eventId).single().id!!
        val taskId = UUID.randomUUID()
        val teamId = UUID.randomUUID()
        jdbc.update("INSERT INTO tasks (id, stage_id, title, sort_order) VALUES (?, ?, 'Task 1', 0)", taskId, stageId)
        jdbc.update(
            "INSERT INTO teams (id, event_id, school_id, name, captain_id) VALUES (?, ?, ?, 'Team', ?)",
            teamId, eventId, UUID.randomUUID(), ownerId
        )
        jdbc.update(
            "INSERT INTO answers (id, team_id, task_id, answer) VALUES (?, ?, ?, '42')",
            UUID.randomUUID(), teamId, taskId
        )

        assertEquals(409, deleteStage(eventId, stageId).status)
        assertEquals(1, stages(eventId).size)
    }

    @Test
    fun `deleting unknown stage or without permission is rejected`() {
        val eventId = seedEvent()
        val otherEventId = seedEvent()
        create(otherEventId, """{"name":"Other"}""")
        val otherStageId = stages(otherEventId).single().id!!

        assertEquals(404, deleteStage(eventId, UUID.randomUUID()).status)
        assertEquals(404, deleteStage(eventId, otherStageId).status)
        assertEquals(403, deleteStage(otherEventId, otherStageId, "ORGANISER", UUID.randomUUID()).status)
        assertEquals(403, deleteStage(otherEventId, otherStageId, "USER", UUID.randomUUID()).status)
        assertEquals(
            401,
            mockMvc.perform(delete("/api/events/{eventId}/stages/{stageId}", otherEventId, otherStageId).with(csrf()))
                .andReturn().response.status
        )
    }
}
