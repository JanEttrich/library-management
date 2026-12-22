package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.authentication.LibraryUserDetailsService;
import io.github.janettrich.librarymanagement.author.AuthorRequest;
import io.github.janettrich.librarymanagement.author.AuthorResponse;
import io.github.janettrich.librarymanagement.config.JwtProperties;
import io.github.janettrich.librarymanagement.config.ProblemDetailAccessDeniedHandler;
import io.github.janettrich.librarymanagement.config.ProblemDetailAuthenticationEntryPoint;
import io.github.janettrich.librarymanagement.config.SecurityConfig;
import io.github.janettrich.librarymanagement.copy.CopyService;
import io.github.janettrich.librarymanagement.exception.ConflictException;
import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(BookController.class)
@Import({SecurityConfig.class, ProblemDetailAccessDeniedHandler.class, ProblemDetailAuthenticationEntryPoint.class})
@ActiveProfiles("test")
public class BookControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtProperties jwtProperties;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private CopyService copyService;

    @MockitoBean
    private LibraryUserDetailsService userDetailsService;

    private static final long ID = 1L;

    @Test
    void testReturnProblemDetailForMissingBook() throws Exception {

        when(bookService.retrieveBook(ID)).thenThrow(new ObjectNotFoundException("Could not find a book with given id " + ID));
        mvc.perform(get("/api/v1/books/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Could not find a book with given id " + ID));
    }

    @Test
    void testReturnProblemDetailForBookConflict() throws Exception {
        String isbn = "1111222233334";

        AuthorRequest authorRequest = new AuthorRequest("name", LocalDate.now());
        BookRequest bookRequest = new BookRequest(isbn, "title", "desc", "pub", 2000, "genre", Set.of(authorRequest));

        when(bookService.createBook(any(BookRequest.class))).thenThrow(new ConflictException("Book with given ISBN " + isbn + " already exists"));
        mvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Book with given ISBN " + isbn + " already exists"));
    }

    @Test
    void testReturnProblemDetailsForValidationError() throws Exception {
        BookRequest bookRequest = new BookRequest("", "", "", "", 1233, "", Collections.emptySet());
        mvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors", aMapWithSize(3)))
                .andExpect(jsonPath("$.errors.authors", hasSize(1)))
                .andExpect(jsonPath("$.errors.isbn", hasSize(2)))
                .andExpect(jsonPath("$.errors.title", hasSize(1)));
    }

    @Test
    void testReturnCreatedOnBookCreation() throws Exception {
        String isbn = "1111222233334";
        LocalDate date = LocalDate.now();

        AuthorRequest authorRequest = new AuthorRequest("name", date);
        BookRequest bookRequest = new BookRequest(isbn, "title", "desc", "pub", 2000, "genre", Set.of(authorRequest));

        when(bookService.createBook(bookRequest)).thenReturn(new BookResponse(ID, isbn, "title", "desc", "pub", 2000, "genre", 0, Set.of(new AuthorResponse(ID, "name", date))));

        mvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID))
                .andExpect(jsonPath("$.title").value("title"))
                .andExpect(jsonPath("$.authors[0].id").value(ID));

    }

    @Test
    void testReturnNoContentOnBookDeletion() throws Exception {
        mvc.perform(delete("/api/v1/books/{id}", ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_LIBRARIAN"))))
                .andExpect(status().isNoContent());

        verify(bookService, times(1)).deleteBook(ID);
    }

    @Test
    void testBookRetrievalWithoutAuth() throws Exception {
        when(bookService.retrieveBook(ID)).thenReturn(new BookResponse(ID, "1111222233334", "title", "desc", "pub", 2000, "genre", 0, Set.of()));

        mvc.perform(get("/api/v1/books/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID));
    }

    @Test
    void testBookCreationWithoutAuth() throws Exception {
        mvc.perform(post("/api/v1/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Authentication required"))
                .andExpect(jsonPath("$.instance").value("/api/v1/books"));

        verifyNoInteractions(bookService);
    }

    @Test
    void testBookCreationWithInvalidToken() throws Exception {
        mvc.perform(post("/api/v1/books").header(HttpHeaders.AUTHORIZATION, "Bearer abcd"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid or expired token"));

        verifyNoInteractions(bookService);
    }

    @Test
    void testBookCreationWithExpiredToken() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(String.valueOf(ID))
                .issuedAt(now.minus(2, ChronoUnit.HOURS))
                .expiresAt(now.minus(1, ChronoUnit.HOURS))
                .claim("roles", List.of("ROLE_LIBRARIAN"))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mvc.perform(delete("/api/v1/books/{id}", ID).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.detail").value("Invalid or expired token"));

        verifyNoInteractions(bookService);
    }

    @Test
    void testPublicEndpointRejectsInvalidToken() throws Exception {
        // The bearer token filter runs before permitAll(), so a bad token fails even on public endpoints
        mvc.perform(get("/api/v1/books/{id}", ID).header(HttpHeaders.AUTHORIZATION, "Bearer abcd"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid or expired token"));

        verifyNoInteractions(bookService);
    }

    @Test
    void testBookCreationAsMember() throws Exception {
        String isbn = "1111222233334";

        AuthorRequest authorRequest = new AuthorRequest("name", LocalDate.now());
        BookRequest bookRequest = new BookRequest(isbn, "title", "desc", "pub", 2000, "genre", Set.of(authorRequest));

        mvc.perform(post("/api/v1/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(bookRequest))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MEMBER"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Access denied"));

        verifyNoInteractions(bookService);
    }

    @Test
    void testRoleHierarchy() throws Exception {
        mvc.perform(delete("/api/v1/books/{id}", ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());

        verify(bookService, times(1)).deleteBook(ID);
    }
}
