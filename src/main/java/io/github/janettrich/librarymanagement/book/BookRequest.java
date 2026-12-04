package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.AuthorRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.HashSet;
import java.util.Set;

public record BookRequest(@Pattern(regexp = "\\d{13}", message = "ISBN contain exactly 13 digits (trim dashes)")
                          @NotBlank(message = "ISBN is mandatory")
                          String isbn,
                          @NotBlank(message = "Book title is mandatory")
                          String title,
                          String description,
                          String publisher,
                          Integer publishedYear,
                          String genre,
                          @NotEmpty(message = "A book has to have at least one author")
                          Set<@Valid @NotNull AuthorRequest> authors) {

    public Book toBook() {
        return new Book(null, isbn, title, description, publisher, publishedYear, genre, new HashSet<>());
    }
}
