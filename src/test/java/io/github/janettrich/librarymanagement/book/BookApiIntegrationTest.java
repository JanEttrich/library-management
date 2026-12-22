package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.TestcontainersConfiguration;
import io.github.janettrich.librarymanagement.authentication.LoginRequest;
import io.github.janettrich.librarymanagement.authentication.TokenResponse;
import io.github.janettrich.librarymanagement.author.AuthorRequest;
import io.github.janettrich.librarymanagement.copy.CopyStatus;
import io.github.janettrich.librarymanagement.copy.CopyStatusRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class BookApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String loginToken;

    @BeforeEach
    void setUp() throws Exception {
        this.jdbcTemplate.execute("INSERT INTO users(membership_number, name, email, password_hash, role, status) VALUES ('MEM-' || lpad(nextval('membership_number_seq')::text, 6, '0'), 'librarian', 'librarian@library.test', '{bcrypt}$2a$10$.9.0XRrdKeSTzLAFSBxkHOjyzeAfaOGi7S68VKufeapxZGDmwlMwO', 'LIBRARIAN', 'ACTIVE')");

        LoginRequest loginRequest = new LoginRequest("librarian@library.test", "librarian");
        String response = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        TokenResponse tokenResponse = jsonMapper.readValue(response, TokenResponse.class);
        this.loginToken = tokenResponse.token();
    }

    @AfterEach
    void tearDown() {
        this.jdbcTemplate.execute("TRUNCATE TABLE book, author, users RESTART IDENTITY CASCADE");
    }

    @Test
    void testBookLifecycle() throws Exception {
        String isbn = "1111222233334";
        LocalDate date = LocalDate.now();

        AuthorRequest authorRequest = new AuthorRequest("testAuthor", date);
        BookRequest bookRequest = new BookRequest(isbn, "testTitle", "desc", "pub", 2000, "genre", Set.of(authorRequest));

        String bookJson = mvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("testTitle"))
                .andExpect(jsonPath("$.availableCopyCount").value(0))
                .andReturn().getResponse().getContentAsString();
        long id = jsonMapper.readTree(bookJson).get("id").asLong();

        BookRequest bookUpdate = new BookRequest(isbn, "newTitle", "desc", "pub", 2000, "genre", Set.of(authorRequest));
        mvc.perform(put("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("newTitle"))
                .andExpect(jsonPath("$.id").value(id));

        mvc.perform(get("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("newTitle"));

        mvc.perform(post("/api/v1/books/{id}/copies", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("BR-11: Disallow book deletion with an existing copy on loan")
    void testBookDeletionWithLoanedCopy() throws Exception {
        String isbn = "1111222233334";
        LocalDate date = LocalDate.now();

        AuthorRequest authorRequest = new AuthorRequest("testAuthor", date);
        BookRequest bookRequest = new BookRequest(isbn, "testTitle", "desc", "pub", 2000, "genre", Set.of(authorRequest));

        // Create book and add one copy
        String bookJson = mvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("testTitle"))
                .andExpect(jsonPath("$.availableCopyCount").value(0))
                .andReturn().getResponse().getContentAsString();
        long id = jsonMapper.readTree(bookJson).get("id").asLong();

        mvc.perform(post("/api/v1/books/{id}/copies", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isCreated());

        String copyListJson = mvc.perform(get("/api/v1/books/{id}/copies", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long copyId = jsonMapper.readTree(copyListJson).get(0).get("id").asLong();

        // Change copy status to ON_LOAN and try book deletion
        CopyStatusRequest statusRequest = new CopyStatusRequest(CopyStatus.ON_LOAN);
        mvc.perform(patch("/api/v1/copies/{copyId}", copyId)
                        .header("Authorization", "Bearer " + loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/copies/{copyId}", copyId)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(jsonPath("$.status").value(CopyStatus.ON_LOAN.name()));

        mvc.perform(delete("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isConflict());

        // Revert copy status and delete book (should delete copy)
        statusRequest = new CopyStatusRequest(CopyStatus.AVAILABLE);
        mvc.perform(patch("/api/v1/copies/{copyId}", copyId)
                        .header("Authorization", "Bearer " + loginToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isNoContent());

        mvc.perform(delete("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/books/{id}", id)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/copies/{copyId}", copyId)
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isNotFound());
    }
}
