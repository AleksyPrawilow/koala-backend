package com.koalagroup.koala

import com.koalagroup.koala.domain.entities.Role
import com.koalagroup.koala.domain.entities.User
import com.koalagroup.koala.domain.entities.UserStatus
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresUserJpaRepository
import com.koalagroup.koala.infrastructure.database.postgres.mappers.toEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.sql.Date
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.assertNotNull

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class TeamsTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var userJpaRepository: PostgresUserJpaRepository

    @Autowired
    lateinit var passwordEncoder: PasswordEncoder

    @PersistenceContext
    lateinit var entityManager: EntityManager

    private lateinit var mockMvc: MockMvc
    private val password = "Password1!"

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean(FilterChainProxy::class.java))
            .build()
    }

    private fun seedUserAndLogin(roleName: String = "USER"): Pair<UUID, Cookie> {
        val email = "${roleName.lowercase()}-${UUID.randomUUID()}@example.com"
        val roleId = jdbc.queryForObject("SELECT id FROM roles WHERE name = ?", Long::class.java, roleName)!!
        val saved = userJpaRepository.save(
            User(
                firstName = "Zofia",
                lastName = "Kowalska",
                email = email,
                role = Role(roleId, roleName),
                passwordSalt = "-",
                passwordHash = passwordEncoder.encode(password) ?: error("Password encoding failed"),
                status = UserStatus.ACTIVE
            ).toEntity()
        )
        entityManager.flush()
        entityManager.clear()

        val result = mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"$email","password":"$password"}""")
                .with(csrf())
        ).andExpect(status().isOk).andReturn()

        val cookie = assertNotNull(result.response.getCookie("AUTH_TOKEN"))
        return saved.id!! to cookie
    }

    private fun seedEvent(
        status: String = "PUBLISHED",
        maxTeams: Int = 10,
        deadline: Instant = Instant.now().plus(7, ChronoUnit.DAYS)
    ): UUID {
        val eventId = UUID.randomUUID()
        jdbc.update(
            """
            INSERT INTO events (id, name, participant_category, max_teams, status, start_date, end_date, registration_deadline)
            VALUES (?, ?, 'SECONDARY', ?, ?, ?, ?, ?)
            """.trimIndent(),
            eventId,
            "KOALA-${UUID.randomUUID()}",
            maxTeams,
            status,
            Date.valueOf(LocalDate.now()),
            Date.valueOf(LocalDate.now().plusDays(30)),
            Timestamp.from(deadline)
        )
        return eventId
    }

    private fun teamPayload(
        eventId: UUID,
        schoolId: UUID = UUID.randomUUID(),
        name: String = "Matematyczne Koale",
        membersJson: String = """[{"firstName":"Michał","lastName":"Nowak"},{"firstName":"Lena","lastName":"Zielińska"}]"""
    ): String = """
        {
          "eventId": "$eventId",
          "schoolId": "$schoolId",
          "name": "$name",
          "members": $membersJson
        }
    """.trimIndent()

    @Test
    fun `student creates a team and can fetch it via my teams endpoint`() {
        val (captainId, cookie) = seedUserAndLogin("USER")
        val eventId = seedEvent()
        val schoolId = UUID.randomUUID()

        mockMvc.perform(
            post("/api/teams")
                .cookie(cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId, schoolId, "Matematyczne Koale"))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").isNotEmpty)
            .andExpect(jsonPath("$.eventId").value(eventId.toString()))
            .andExpect(jsonPath("$.schoolId").value(schoolId.toString()))
            .andExpect(jsonPath("$.name").value("Matematyczne Koale"))
            .andExpect(jsonPath("$.captainId").value(captainId.toString()))
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.guardianConfirmed").value(false))
            .andExpect(jsonPath("$.members.length()").value(2))
            .andExpect(jsonPath("$.members[0].firstName").value("Michał"))
            .andExpect(jsonPath("$.members[1].lastName").value("Zielińska"))

        mockMvc.perform(get("/api/teams/my").cookie(cookie))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].name").value("Matematyczne Koale"))
            .andExpect(jsonPath("$[0].members.length()").value(2))
    }

    @Test
    fun `rejects unauthenticated requests with 401 and non-student roles with 403`() {
        val eventId = seedEvent()
        val (_, organiserCookie) = seedUserAndLogin("ORGANISER")

        mockMvc.perform(
            post("/api/teams")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId))
        ).andExpect(status().isUnauthorized)

        mockMvc.perform(
            post("/api/teams")
                .cookie(organiserCookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId))
        ).andExpect(status().isForbidden)
    }

    @Test
    fun `rejects invalid payload with 400 and field details`() {
        val (_, cookie) = seedUserAndLogin("USER")
        val eventId = seedEvent()

        mockMvc.perform(
            post("/api/teams")
                .cookie(cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    teamPayload(
                        eventId = eventId,
                        name = "",
                        membersJson = """[{"firstName":"Only","lastName":"One"}]"""
                    )
                )
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.name").isNotEmpty)
            .andExpect(jsonPath("$.fields.members").isNotEmpty)
    }

    @Test
    fun `rejects unknown event with 404 and draft or expired event with 400`() {
        val (_, cookie) = seedUserAndLogin("USER")
        val draftEventId = seedEvent(status = "DRAFT")
        val expiredEventId = seedEvent(deadline = Instant.now().minus(1, ChronoUnit.HOURS))

        mockMvc.perform(
            post("/api/teams")
                .cookie(cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(UUID.randomUUID()))
        ).andExpect(status().isNotFound)

        mockMvc.perform(
            post("/api/teams")
                .cookie(cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(draftEventId))
        ).andExpect(status().isBadRequest)

        mockMvc.perform(
            post("/api/teams")
                .cookie(cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(expiredEventId))
        ).andExpect(status().isBadRequest)
    }

    @Test
    fun `returns 409 for duplicate captain, duplicate team name, and reached team limit`() {
        val (_, captain1Cookie) = seedUserAndLogin("USER")
        val (_, captain2Cookie) = seedUserAndLogin("USER")
        val eventId = seedEvent(maxTeams = 1)

        mockMvc.perform(
            post("/api/teams")
                .cookie(captain1Cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId, name = "Koale"))
        ).andExpect(status().isCreated)

        mockMvc.perform(
            post("/api/teams")
                .cookie(captain1Cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId, name = "Druga Nazwa"))
        ).andExpect(status().isConflict)

        mockMvc.perform(
            post("/api/teams")
                .cookie(captain2Cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId, name = "KOALE"))
        ).andExpect(status().isConflict)

        mockMvc.perform(
            post("/api/teams")
                .cookie(captain2Cookie)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(teamPayload(eventId, name = "Inne Koale"))
        ).andExpect(status().isConflict)
    }
}
