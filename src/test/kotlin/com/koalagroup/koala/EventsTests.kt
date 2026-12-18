package com.koalagroup.koala

import com.koalagroup.koala.domain.entities.Event
import com.koalagroup.koala.domain.entities.EventStatus
import com.koalagroup.koala.domain.entities.ParticipantCategory
import com.koalagroup.koala.domain.entities.Role
import com.koalagroup.koala.domain.entities.User
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresUserJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.hamcrest.Matchers.endsWith
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.test.assertEquals

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional // every test is rolled back, so the seeded data never leaks between tests
class EventsTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var userJpaRepository: PostgresUserJpaRepository

    @Autowired
    lateinit var eventJpaRepository: PostgresEventJpaRepository

    @PersistenceContext
    lateinit var entityManager: EntityManager

    lateinit var mockMvc: MockMvc

    private lateinit var organiser: UUID

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean(FilterChainProxy::class.java))
            .build()

        val roleId = jdbc.queryForObject("SELECT id FROM roles WHERE name = ?", Long::class.java, Role.ORGANISER)!!
        organiser = userJpaRepository.save(
            User(
                firstName = "Olga",
                lastName = "Organizator",
                email = "${UUID.randomUUID()}@example.com",
                role = Role(roleId, Role.ORGANISER),
                passwordSalt = "-",
                passwordHash = "hash"
            ).toEntity()
        ).id!!
        entityManager.flush()
        entityManager.clear()
    }

    private fun body(
        name: String = "Koala 2026 - SP",
        category: String = "PRIMARY",
        maxTeams: Int? = 30,
        startDate: String = "2026-03-01",
        endDate: String = "2026-06-15",
        registrationDeadline: String = "2026-03-07T23:59:00+01:00",
        notes: String? = "Prosimy o legitymacje."
    ): String = """
        {
          "name": "$name",
          "description": "Konkurs dla drużyn",
          "participantCategory": "$category",
          "maxTeams": ${maxTeams ?: "null"},
          "participantNotes": ${notes?.let { "\"$it\"" } ?: "null"},
          "startDate": "$startDate",
          "endDate": "$endDate",
          "registrationDeadline": "$registrationDeadline"
        }
    """.trimIndent()

    private fun create(json: String, role: String = Role.ORGANISER, actor: UUID = organiser): ResultActions =
        mockMvc.perform(
            post("/api/events").contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .with(user(actor.toString()).roles(role))
                .with(csrf())
        )

    // ---- create

    @Test
    fun `organiser creates a published event`() {
        create(body())
            .andExpect(status().isCreated)
            .andExpect(header().string("Location", endsWith("/api/events/" + eventJpaRepository.findAll().single().id)))
            .andExpect(jsonPath("$.name").value("Koala 2026 - SP"))
            .andExpect(jsonPath("$.participantCategory").value("PRIMARY"))
            .andExpect(jsonPath("$.maxTeams").value(30))
            .andExpect(jsonPath("$.participantNotes").value("Prosimy o legitymacje."))
            .andExpect(jsonPath("$.status").value("PUBLISHED"))
            .andExpect(jsonPath("$.startDate").value("2026-03-01"))
            .andExpect(jsonPath("$.endDate").value("2026-06-15"))
            .andExpect(jsonPath("$.createdBy").value(organiser.toString()))

        val saved = eventJpaRepository.findAll().single()
        assertEquals(organiser, saved.createdBy)
        assertEquals("2026-03-07T22:59:00Z", saved.registrationDeadline.toInstant().toString())
    }

    @Test
    fun `administrator can create an event`() {
        create(body(), role = Role.ADMIN).andExpect(status().isCreated)
    }

    @Test
    fun `notes for participants are optional`() {
        create(body(notes = null))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.participantNotes").doesNotExist())
    }

    @Test
    fun `regular user cannot create an event`() {
        create(body(), role = "USER").andExpect(status().isForbidden)
        assertEquals(0, eventJpaRepository.count())
    }

    @Test
    fun `anonymous request is rejected`() {
        mockMvc.perform(
            post("/api/events").contentType(MediaType.APPLICATION_JSON).content(body()).with(csrf())
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `missing fields are reported per field`() {
        create("{}")
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.name").exists())
            .andExpect(jsonPath("$.fields.participantCategory").exists())
            .andExpect(jsonPath("$.fields.maxTeams").exists())
            .andExpect(jsonPath("$.fields.startDate").exists())
            .andExpect(jsonPath("$.fields.endDate").exists())
            .andExpect(jsonPath("$.fields.registrationDeadline").exists())
    }

    @Test
    fun `max teams must be positive`() {
        create(body(maxTeams = 0))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.maxTeams").exists())
    }

    @Test
    fun `unknown participant category is rejected`() {
        create(body(category = "UNIVERSITY")).andExpect(status().isBadRequest)
    }

    @Test
    fun `end date cannot be before start date`() {
        create(body(startDate = "2026-06-15", endDate = "2026-03-01", registrationDeadline = "2026-03-01T12:00:00+01:00"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.endDate").exists())
    }

    @Test
    fun `registration deadline cannot be after end date`() {
        create(body(registrationDeadline = "2026-06-16T10:00:00+02:00"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.registrationDeadline").exists())
    }

    @Test
    fun `registration deadline may fall after the start date`() {
        create(body(registrationDeadline = "2026-03-07T23:59:00+01:00", startDate = "2026-03-01"))
            .andExpect(status().isCreated)
    }

    @Test
    fun `event name must be unique ignoring case`() {
        create(body(name = "Koala 2026")).andExpect(status().isCreated)
        create(body(name = "  KOALA 2026 "))
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.message").exists())
        assertEquals(1, eventJpaRepository.count())
    }

    // ---- get

    @Test
    fun `created event can be fetched by id`() {
        create(body()).andExpect(status().isCreated)
        val id = eventJpaRepository.findAll().single().id

        mockMvc.perform(get("/api/events/{id}", id).with(user(organiser.toString()).roles("USER")))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.name").value("Koala 2026 - SP"))
    }

    @Test
    fun `unknown event returns 404`() {
        mockMvc.perform(get("/api/events/{id}", UUID.randomUUID()).with(user(organiser.toString()).roles("USER")))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `malformed event id returns 400`() {
        mockMvc.perform(get("/api/events/{id}", "not-a-uuid").with(user(organiser.toString()).roles("USER")))
            .andExpect(status().isBadRequest)
    }

    // ---- list

    private fun saveEvent(
        name: String,
        status: EventStatus,
        startDate: LocalDate,
        endDate: LocalDate = startDate.plusMonths(2)
    ) {
        eventJpaRepository.save(
            Event(
                name = name,
                participantCategory = ParticipantCategory.PRIMARY,
                maxTeams = 30,
                status = status,
                startDate = startDate,
                endDate = endDate,
                registrationDeadline = OffsetDateTime.parse("${startDate}T23:59:00+01:00"),
                createdBy = organiser
            ).toEntity()
        )
    }

    @Test
    fun `anonymous request to list events is rejected`() {
        mockMvc.perform(get("/api/events"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `authenticated user gets only published events ordered by start date`() {
        saveEvent("Draft Event", EventStatus.DRAFT, LocalDate.of(2026, 2, 1))
        saveEvent("Finished Event", EventStatus.FINISHED, LocalDate.of(2025, 10, 1))
        saveEvent("Archived Event", EventStatus.ARCHIVED, LocalDate.of(2025, 1, 1))
        saveEvent("Later Published Event", EventStatus.PUBLISHED, LocalDate.of(2026, 10, 15))
        saveEvent("Earlier Published Event", EventStatus.PUBLISHED, LocalDate.of(2026, 3, 1))
        entityManager.flush()
        entityManager.clear()

        mockMvc.perform(get("/api/events").with(user(organiser.toString()).roles("USER")))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].name").value("Earlier Published Event"))
            .andExpect(jsonPath("$[0].status").value("PUBLISHED"))
            .andExpect(jsonPath("$[1].name").value("Later Published Event"))
            .andExpect(jsonPath("$[1].status").value("PUBLISHED"))
    }

    @Test
    fun `list events returns empty array when no published events exist`() {
        saveEvent("Only Draft", EventStatus.DRAFT, LocalDate.of(2026, 4, 1))
        entityManager.flush()
        entityManager.clear()

        mockMvc.perform(get("/api/events").with(user(organiser.toString()).roles("USER")))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
    }
}
