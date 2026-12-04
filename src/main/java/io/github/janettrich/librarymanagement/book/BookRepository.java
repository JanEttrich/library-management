package io.github.janettrich.librarymanagement.book;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {
    @EntityGraph(attributePaths = "authors")
    Optional<Book> findBookWithAuthorsById(Long id);

    boolean existsBookByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);


}
