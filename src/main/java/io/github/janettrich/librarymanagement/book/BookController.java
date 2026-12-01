package io.github.janettrich.librarymanagement.book;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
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
    @Transactional
    public BookDTO retrieveBook(@PathVariable long id) {
        return bookService.retrieveBook(id);
    }

    @PostMapping
    public ResponseEntity<Void> createBook(@RequestBody BookDTO bookDTO) {
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateBook(@PathVariable long id, @RequestBody BookDTO bookDTO) {
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBook(@PathVariable long id) {
        bookService.deleteBook(id);
    }

    @PostMapping("/{id}/copies")
    public ResponseEntity<Void> addCopy(@PathVariable long id) {
        return ResponseEntity.ok().build();
    }


}
