package io.github.janettrich.librarymanagement.book;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {
    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public ResponseEntity<List<Book>> searchBooks(
            @RequestParam String query,
            @RequestParam String genre,
            @RequestParam int page,
            @RequestParam int size,
            @RequestParam boolean sort) {
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public BookResponse retrieveBook(@PathVariable long id) {
        return bookService.retrieveBook(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse createBook(@RequestBody @Valid BookRequest bookRequest) {
        return bookService.createBook(bookRequest);
    }

    @PutMapping("/{id}")
    public BookResponse updateBook(@PathVariable long id, @RequestBody @Valid BookRequest bookRequest) {
        return bookService.updateBook(id, bookRequest);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBook(@PathVariable long id) {
        bookService.deleteBook(id);
    }

    @PostMapping("/{bookId}/copies")
    @ResponseStatus(HttpStatus.OK)
    public BookResponse addCopy(@PathVariable long bookId) {
        return bookService.addCopy(bookId);
    }
}
