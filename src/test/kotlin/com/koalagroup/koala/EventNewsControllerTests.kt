package com.koalagroup.koala

import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventNewsEntity
import com.koalagroup.koala.infrastructure.database.postgres.entities.PostgresEventNewsJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.getBean
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.security.web.FilterChainProxy
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@Transactional
class EventNewsControllerTests {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var eventNewsJpaRepository: PostgresEventNewsJpaRepository

    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters<DefaultMockMvcBuilder>(context.getBean<FilterChainProxy>())
            .build()
        eventNewsJpaRepository.deleteAll()
    }

    private fun create(role: String, title: String = "News", content: String = "Details"): ResultActions =
        mockMvc.perform(
            post("/api/event-news")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"$title","content":"$content"}""")
                .with(user("test").roles(role))
                .with(csrf())
        )

    private fun update(role: String, id: Long, title: String = "Updated", content: String = "Updated details"): ResultActions =
        mockMvc.perform(
            put("/api/event-news/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"title":"$title","content":"$content"}""")
                .with(user("test").roles(role))
                .with(csrf())
        )

    private fun deleteNews(role: String, id: Long): ResultActions =
        mockMvc.perform(
            delete("/api/event-news/{id}", id)
                .with(user("test").roles(role))
                .with(csrf())
        )

    private fun seed(): Long =
        eventNewsJpaRepository.save(
            PostgresEventNewsEntity(title = "Existing", content = "Existing content")
        ).id!!

    private fun idFrom(body: String): Long =
        Regex("\"id\":(\\d+)").find(body)?.groupValues?.get(1)?.toLong()
            ?: error("Response did not contain an event news id: $body")

    @Test
    fun `event news is viewable by any authenticated user only`() {
        // Arrange
        val id = seed()

        // Act
        val anonymousList = mockMvc.perform(get("/api/event-news")).andReturn()
        val userList = mockMvc.perform(get("/api/event-news").with(user("reader").roles("USER"))).andReturn()
        val userItem = mockMvc.perform(get("/api/event-news/{id}", id).with(user("reader").roles("USER"))).andReturn()
        val anonymousItem = mockMvc.perform(get("/api/event-news/{id}", id)).andReturn()

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED.value(), anonymousList.response.status)
        assertEquals(HttpStatus.OK.value(), userList.response.status)
        assertTrue(userList.response.contentAsString.contains("\"id\":$id"))
        assertTrue(userList.response.contentAsString.contains("\"title\":\"Existing\""))
        assertEquals(HttpStatus.OK.value(), userItem.response.status)
        assertEquals(HttpStatus.UNAUTHORIZED.value(), anonymousItem.response.status)
    }

    @Test
    fun `admins and organisers can create update and delete event news`() {
        // Arrange
        val adminTitle = "Admin news"
        val adminContent = "From admin"

        // Act
        val adminNews = create("ADMIN", adminTitle, adminContent).andReturn()
        val adminNewsId = idFrom(adminNews.response.contentAsString)
        val organiserUpdate = update("ORGANISER", adminNewsId, "Organiser update", "Updated by organiser").andReturn()
        val adminDelete = deleteNews("ADMIN", adminNewsId).andReturn()
        val organiserNews = create("ORGANISER", "Organiser news", "From organiser").andReturn()
        val organiserNewsId = idFrom(organiserNews.response.contentAsString)
        val adminUpdate = update("ADMIN", organiserNewsId, "Admin update", "Updated by admin").andReturn()
        val organiserDelete = deleteNews("ORGANISER", organiserNewsId).andReturn()

        // Assert
        assertEquals(HttpStatus.CREATED.value(), adminNews.response.status)
        assertTrue(adminNews.response.contentAsString.contains("\"createdAt\":"))
        assertEquals(HttpStatus.OK.value(), organiserUpdate.response.status)
        assertTrue(organiserUpdate.response.contentAsString.contains("\"title\":\"Organiser update\""))
        assertEquals(HttpStatus.NO_CONTENT.value(), adminDelete.response.status)
        assertEquals(HttpStatus.CREATED.value(), organiserNews.response.status)
        assertEquals(HttpStatus.OK.value(), adminUpdate.response.status)
        assertEquals(HttpStatus.NO_CONTENT.value(), organiserDelete.response.status)
        assertTrue(eventNewsJpaRepository.findAll().isEmpty())
    }

    @Test
    fun `other authenticated users cannot create update or delete event news`() {
        // Arrange
        val existingId = seed()

        // Act
        val createResponse = create("USER").andReturn()
        val updateResponse = update("USER", existingId).andReturn()
        val deleteResponse = deleteNews("USER", existingId).andReturn()

        // Assert
        assertEquals(HttpStatus.FORBIDDEN.value(), createResponse.response.status)
        assertEquals(HttpStatus.FORBIDDEN.value(), updateResponse.response.status)
        assertEquals(HttpStatus.FORBIDDEN.value(), deleteResponse.response.status)
        assertTrue(eventNewsJpaRepository.findById(existingId).isPresent)
    }

    @Test
    fun `invalid content and missing event news return client errors`() {
        // Arrange
        val missingId = Long.MAX_VALUE

        // Act
        val blankTitle = create("ADMIN", title = " ").andReturn()
        val blankContent = create("ADMIN", content = "").andReturn()
        val longTitle = create("ADMIN", title = "x".repeat(256)).andReturn()
        val updateMissing = update("ADMIN", missingId).andReturn()
        val deleteMissing = deleteNews("ORGANISER", missingId).andReturn()
        val readMissing = mockMvc.perform(
            get("/api/event-news/{id}", missingId).with(user("reader").roles("USER"))
        ).andReturn()

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST.value(), blankTitle.response.status)
        assertEquals(HttpStatus.BAD_REQUEST.value(), blankContent.response.status)
        assertEquals(HttpStatus.BAD_REQUEST.value(), longTitle.response.status)
        assertEquals(HttpStatus.NOT_FOUND.value(), updateMissing.response.status)
        assertEquals(HttpStatus.NOT_FOUND.value(), deleteMissing.response.status)
        assertEquals(HttpStatus.NOT_FOUND.value(), readMissing.response.status)
    }
}
