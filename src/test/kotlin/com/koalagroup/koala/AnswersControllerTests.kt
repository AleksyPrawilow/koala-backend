package com.koalagroup.koala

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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.sql.Date
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class AnswersControllerTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var jdbc: JdbcTemplate

    private lateinit var mockMvc: MockMvc
    private val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean<FilterChainProxy>())
            .build()
    }

    private fun seedCaptain(): UUID {
        val id = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO users (id, email, first_name, last_name, password_salt, password_hash, role_id)
            VALUES (?, ?, 'Test', 'Captain', '-', 'hash', (SELECT id FROM roles WHERE name = 'USER'))
            """.trimIndent(),
            id, "$id@example.com"
        )
        return id
    }

    private fun seedEvent(
        status: String = "PUBLISHED",
        start: LocalDate = today.minusDays(5),
        end: LocalDate = today.plusDays(5)
    ): UUID {
        val id = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO events (id, name, participant_category, max_teams, status, start_date, end_date, registration_deadline)
            VALUES (?, ?, 'PRIMARY', 10, ?, ?, ?, now())
            """.trimIndent(),
            id, "Event $id", status, Date.valueOf(start), Date.valueOf(end)
        )
        return id
    }

    private fun seedTask(eventId: UUID): UUID {
        val stageId = UUID.randomUUID()
        val taskId = UUID.randomUUID()
        val order = jdbc.queryForObject(
            "SELECT count(*) FROM event_stages WHERE event_id = ?", Int::class.java, eventId
        )!!
        jdbc.update(
            "INSERT INTO event_stages (id, event_id, name, sort_order) VALUES (?, ?, 'Stage', ?)",
            stageId, eventId, order
        )
        jdbc.update("INSERT INTO tasks (id, stage_id, title, sort_order) VALUES (?, ?, 'Task', 0)", taskId, stageId)
        return taskId
    }

    private fun seedTeam(eventId: UUID, captainId: UUID, status: String = "APPROVED"): UUID {
        val id = UUID.randomUUID()
        jdbc.update(
            "INSERT INTO teams (id, event_id, school_id, name, captain_id, status) VALUES (?, ?, ?, ?, ?, ?)",
            id, eventId, UUID.randomUUID(), "Team $id", captainId, status
        )
        return id
    }

    private fun saveBody(eventId: UUID, actorId: UUID, body: String, role: String = "USER"): MockHttpServletResponse =
        mockMvc.perform(
            post("/api/events/{eventId}/answers", eventId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(user(actorId.toString()).roles(role))
                .with(csrf())
        ).andReturn().response

    private fun save(
        eventId: UUID,
        actorId: UUID,
        taskId: UUID,
        answer: String,
        role: String = "USER"
    ): MockHttpServletResponse =
        saveBody(eventId, actorId, """{"taskId":"$taskId","answer":"$answer"}""", role)

    private fun list(eventId: UUID, actorId: UUID, role: String = "USER"): MockHttpServletResponse =
        mockMvc.perform(
            get("/api/events/{eventId}/answers", eventId).with(user(actorId.toString()).roles(role))
        ).andReturn().response

    private fun storedAnswers(teamId: UUID): List<String?> =
        jdbc.queryForList("SELECT answer FROM answers WHERE team_id = ?", String::class.java, teamId)

    @Test
    fun `saving twice keeps one answer with the latest text`() {
        val captainId = seedCaptain()
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        val teamId = seedTeam(eventId, captainId)

        val first = save(eventId, captainId, taskId, "41")
        val second = save(eventId, captainId, taskId, "42")

        assertEquals(200, first.status)
        assertEquals(200, second.status)
        assertTrue(second.contentAsString.contains("\"answer\":\"42\""))
        assertEquals(listOf("42"), storedAnswers(teamId))
    }

    @Test
    fun `answer can be cleared with an empty answer`() {
        val captainId = seedCaptain()
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        val teamId = seedTeam(eventId, captainId)
        save(eventId, captainId, taskId, "42")

        assertEquals(200, save(eventId, captainId, taskId, "").status)
        assertEquals(listOf(""), storedAnswers(teamId))
    }

    @Test
    fun `saving changes only the answer of this team in this event`() {
        val captainId = seedCaptain()
        val otherCaptainId = seedCaptain()
        val eventId = seedEvent()
        val otherEventId = seedEvent()
        val taskId = seedTask(eventId)
        val otherEventTaskId = seedTask(otherEventId)
        val teamId = seedTeam(eventId, captainId)
        val rivalTeamId = seedTeam(eventId, otherCaptainId)
        val sameCaptainOtherEventTeamId = seedTeam(otherEventId, captainId)
        save(eventId, captainId, taskId, "old")
        save(eventId, otherCaptainId, taskId, "rival")
        save(otherEventId, captainId, otherEventTaskId, "other event")

        assertEquals(200, save(eventId, captainId, taskId, "new").status)

        assertEquals(listOf("new"), storedAnswers(teamId))
        assertEquals(listOf("rival"), storedAnswers(rivalTeamId))
        assertEquals(listOf("other event"), storedAnswers(sameCaptainOtherEventTeamId))
    }

    @Test
    fun `captain lists only answers of their own team`() {
        val captainId = seedCaptain()
        val otherCaptainId = seedCaptain()
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        seedTeam(eventId, captainId)
        seedTeam(eventId, otherCaptainId)
        save(eventId, captainId, taskId, "mine")
        save(eventId, otherCaptainId, taskId, "theirs")

        val response = list(eventId, captainId)

        assertEquals(200, response.status)
        assertTrue(response.contentAsString.contains("mine"))
        assertTrue(!response.contentAsString.contains("theirs"))
    }

    @Test
    fun `user without an approved team in the event is rejected`() {
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        val outsiderId = seedCaptain()
        seedTeam(seedEvent(), outsiderId)
        val pendingCaptainId = seedCaptain()
        seedTeam(eventId, pendingCaptainId, status = "PENDING")

        for (actorId in listOf(outsiderId, pendingCaptainId)) {
            assertEquals(403, save(eventId, actorId, taskId, "x").status)
            assertEquals(403, list(eventId, actorId).status)
        }
    }

    @Test
    fun `only the USER role can use answers endpoints`() {
        val captainId = seedCaptain()
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        seedTeam(eventId, captainId)

        assertEquals(403, save(eventId, captainId, taskId, "x", role = "ORGANISER").status)
        assertEquals(403, list(eventId, captainId, role = "ORGANISER").status)
        assertEquals(401, mockMvc.perform(get("/api/events/{eventId}/answers", eventId)).andReturn().response.status)
    }

    @Test
    fun `answers can be read but not saved outside the event dates`() {
        val captainId = seedCaptain()
        val events = listOf(
            seedEvent(status = "DRAFT"),
            seedEvent(start = today.plusDays(2), end = today.plusDays(5)),
            seedEvent(start = today.minusDays(5), end = today.minusDays(2))
        )

        for (eventId in events) {
            val taskId = seedTask(eventId)
            seedTeam(eventId, captainId)

            assertEquals(400, save(eventId, captainId, taskId, "x").status)
            assertEquals(200, list(eventId, captainId).status)
        }
    }

    @Test
    fun `answers are accepted on the last day of the event`() {
        val captainId = seedCaptain()
        val eventId = seedEvent(start = today, end = today)
        val taskId = seedTask(eventId)
        seedTeam(eventId, captainId)

        assertEquals(200, save(eventId, captainId, taskId, "x").status)
    }

    @Test
    fun `unknown event and task from another event return not found`() {
        val captainId = seedCaptain()
        val eventId = seedEvent()
        val foreignTaskId = seedTask(seedEvent())
        seedTeam(eventId, captainId)

        assertEquals(404, save(eventId, captainId, foreignTaskId, "x").status)
        assertEquals(404, save(eventId, captainId, UUID.randomUUID(), "x").status)
        assertEquals(404, list(UUID.randomUUID(), captainId).status)
    }

    @Test
    fun `invalid body returns field errors`() {
        val captainId = seedCaptain()
        val eventId = seedEvent()
        val taskId = seedTask(eventId)
        seedTeam(eventId, captainId)

        val empty = saveBody(eventId, captainId, "{}")
        val tooLong = save(eventId, captainId, taskId, "x".repeat(10001))

        assertEquals(400, empty.status)
        assertTrue(empty.contentAsString.contains("\"taskId\""))
        assertTrue(empty.contentAsString.contains("\"answer\""))
        assertEquals(400, tooLong.status)
    }
}
