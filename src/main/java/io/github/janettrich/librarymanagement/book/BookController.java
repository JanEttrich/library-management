package io.github.janettrich.librarymanagement.book;


import io.github.janettrich.librarymanagement.copy.CopyResponse;
import io.github.janettrich.librarymanagement.copy.CopyService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {
    private final BookService bookService;
    private final CopyService copyService;

    public BookController(BookService bookService, CopyService copyService) {
        this.bookService = bookService;
        this.copyService = copyService;
    }

    @GetMapping
    public PagedModel<BookResponse> searchBooks(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String genre,
            @PageableDefault(size = 20, sort = "title") Pageable pageable) {
        return new PagedModel<>(bookService.retrieveBooks(query, genre, pageable));
    }

    @GetMapping("/{id}")
    public BookResponse retrieveBook(@PathVariable long id) {
        return bookService.retrieveBook(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LIBRARIAN')")
    public BookResponse createBook(@RequestBody @Valid BookRequest bookRequest) {
        return bookService.createBook(bookRequest);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('LIBRARIAN')")
    public BookResponse updateBook(@PathVariable long id, @RequestBody @Valid BookRequest bookRequest) {
        return bookService.updateBook(id, bookRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('LIBRARIAN')")
    public void deleteBook(@PathVariable long id) {
        bookService.deleteBook(id);
    }

    @PostMapping("/{bookId}/copies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LIBRARIAN')")
    public CopyResponse addCopy(@PathVariable long bookId) {
        return bookService.addCopy(bookId);
    }

    @GetMapping("/{bookId}/copies")
    @PreAuthorize("hasRole('LIBRARIAN')")
    public List<CopyResponse> getCopies(@PathVariable long bookId) {
        return copyService.retrieveCopies(bookId);
    }
}
