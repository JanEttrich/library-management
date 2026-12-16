package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.AuthorRequest;
import io.github.janettrich.librarymanagement.author.AuthorResponse;
import io.github.janettrich.librarymanagement.copy.CopyService;
import io.github.janettrich.librarymanagement.exception.ConflictException;
import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Set;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(BookController.class)
@AutoConfigureMockMvc(addFilters = false)
public class BookControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private CopyService copyService;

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
        mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(bookRequest)))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Book with given ISBN " + isbn + " already exists"));
    }

    @Test
    void testReturnProblemDetailsForValidationError() throws Exception {
        BookRequest bookRequest = new BookRequest("", "", "", "", 1233, "", Collections.emptySet());
        mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(bookRequest)))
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

        mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(bookRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID))
                .andExpect(jsonPath("$.title").value("title"))
                .andExpect(jsonPath("$.authors[0].id").value(ID));

    }

    @Test
    void testReturnNoContentOnBookDeletion() throws Exception {
        mvc.perform(delete("/api/v1/books/{id}", ID)).andExpect(status().isNoContent());

        verify(bookService, times(1)).deleteBook(ID);
    }
}
