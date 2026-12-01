package io.github.janettrich.librarymanagement.book;

import java.util.Collections;

public record BookDTO(Long id,
                      String isbn,
                      String title,
                      String description,
                      String publisher,
                      Integer publishedYear,
                      String genre) {

    public static BookDTO fromBook(Book book) {
        return new BookDTO(book.getId(), book.getIsbn(), book.getTitle(), book.getDescription(), book.getPublisher(), book.getPublishedYear(), book.getGenre());
    }

    public Book toBook() {
        return new Book(id, isbn, title, description, publisher, publishedYear, genre, Collections.emptySet());
    }
}
