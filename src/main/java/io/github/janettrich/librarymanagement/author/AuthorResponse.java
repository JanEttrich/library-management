package io.github.janettrich.librarymanagement.author;

import java.time.LocalDate;

public record AuthorResponse(Long id, String name, LocalDate birthDate) {

    public static AuthorResponse fromAuthor(Author author) {
        return new AuthorResponse(author.getId(), author.getName(), author.getBirthDate());
    }

}
