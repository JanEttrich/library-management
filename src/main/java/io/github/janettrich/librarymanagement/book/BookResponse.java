package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.AuthorResponse;

import java.util.Set;
import java.util.stream.Collectors;

public record BookResponse(Long id,
                           String isbn,
                           String title,
                           String description,
                           String publisher,
                           Integer publishedYear,
                           String genre,
                           Integer availableCopyCount,
                           Set<AuthorResponse> authors) {
    public static BookResponse fromBook(Book book, int copyCount) {
        Set<AuthorResponse> authors = book.getAuthors().stream().map(AuthorResponse::fromAuthor).collect(Collectors.toSet());

        return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(), book.getDescription(), book.getPublisher(),
                book.getPublishedYear(), book.getGenre(), copyCount, authors);
    }
}
