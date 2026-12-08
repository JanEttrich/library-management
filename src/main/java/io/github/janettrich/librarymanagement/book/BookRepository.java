package io.github.janettrich.librarymanagement.book;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {
    @EntityGraph(attributePaths = "authors")
    Optional<Book> findBookWithAuthorsById(Long id);

    boolean existsBookByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    @Query("""
            SELECT b FROM Book b
            WHERE (:genre IS NULL OR LOWER(b.genre) = :genre)
            AND (:query IS NULL
                OR LOWER(b.title) LIKE :query
                OR b.isbn LIKE :query
                OR EXISTS (
                    SELECT 1 FROM b.authors a
                    WHERE LOWER(a.name) LIKE :query
                ))
            
            """)
    Page<Book> findBooksByQueryAndGenre(String query, String genre, Pageable pageable);

    @EntityGraph(attributePaths = "authors")
    List<Book> findAllWithAuthorsByIdIn(List<Long> ids);


}
