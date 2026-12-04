package io.github.janettrich.librarymanagement.author;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AuthorRequest(@NotBlank(message = "Author name is mandatory") String name,
                            @NotNull(message = "Author birth date is mandatory") LocalDate birthDate) {

}
