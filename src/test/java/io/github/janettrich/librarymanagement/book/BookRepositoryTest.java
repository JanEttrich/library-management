package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.TestcontainersConfiguration;
import io.github.janettrich.librarymanagement.author.Author;
import io.github.janettrich.librarymanagement.author.AuthorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class BookRepositoryTest {
    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private TestEntityManager entityManager;

    // Test data
    //
    // | Book                 | ISBN          | Genre     | Authors                        |
    // |----------------------|---------------|-----------|--------------------------------|
    // | The Hobbit           | 9780000000001 | Fantasy   | J. R. R. Tolkien               |
    // | The Silmarillion     | 9780000000002 | Fantasy   | J. R. R. Tolkien               |
    // | Good Omens           | 9780000000003 | Fantasy   | Terry Pratchett, Neil Gaiman   |
    // | Tolkien: A Biography | 9780000000004 | Biography | Humphrey Carpenter             |
    // | Beowulf              | 9780000000005 | Poetry    | (none)                         |

    private static final Pageable FIRST_PAGE = PageRequest.of(0, 10, Sort.by("title"));

    @BeforeEach
    void setUp() {
        Author tolkien = authorRepository.save(new Author("J. R. R. Tolkien", LocalDate.of(1892, 1, 3)));
        Author pratchett = authorRepository.save(new Author("Terry Pratchett", LocalDate.of(1948, 4, 28)));
        Author gaiman = authorRepository.save(new Author("Neil Gaiman", LocalDate.of(1960, 11, 10)));
        Author carpenter = authorRepository.save(new Author("Humphrey Carpenter", LocalDate.of(1946, 4, 29)));

        bookRepository.save(new Book("9780000000001", "The Hobbit",
                "A hobbit goes on an adventure.", "Allen & Unwin", 1937, "Fantasy", Set.of(tolkien)));
        bookRepository.save(new Book("9780000000002", "The Silmarillion",
                "The history of the Elder Days.", "Allen & Unwin", 1977, "Fantasy", Set.of(tolkien)));
        bookRepository.save(new Book("9780000000003", "Good Omens",
                "An angel and a demon try to stop the apocalypse.", "Gollancz", 1990, "Fantasy",
                Set.of(pratchett, gaiman)));
        bookRepository.save(new Book("9780000000004", "Tolkien: A Biography",
                "The life of J. R. R. Tolkien.", "Allen & Unwin", 1977, "Biography", Set.of(carpenter)));
        bookRepository.save(new Book("9780000000005", "Beowulf",
                "An Old English epic poem.", "Unknown", 1000, "Poetry", Set.of()));

        // Write everything to the database and empty the persistence context, so the tests
        // read real rows instead of the Java objects created above
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnAllBooksSortedByTitleWithoutFilters() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre(null, null, FIRST_PAGE);

        assertEquals(5, searchResult.getTotalElements());
        assertEquals(List.of("Beowulf", "Good Omens", "The Hobbit", "The Silmarillion", "Tolkien: A Biography"),
                titles(searchResult));
    }

    @Test
    void shouldReturnBooksWithMatchingTitle() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%hobbit%", null, FIRST_PAGE);

        assertEquals(1, searchResult.getTotalElements());
        assertEquals(List.of("The Hobbit"), titles(searchResult));
    }

    @Test
    void shouldReturnBooksWithMatchingAuthor() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%j. r. r. tolkien%", null, FIRST_PAGE);

        assertEquals(List.of("The Hobbit", "The Silmarillion"), titles(searchResult));
        for (Book book : searchResult.getContent()) {
            assertTrue(book.getAuthors().stream().anyMatch(author -> "J. R. R. Tolkien".equals(author.getName())),
                    "every result should have J. R. R. Tolkien as author, but '" + book.getTitle() + "' has not");
        }
    }

    @Test
    void shouldReturnBooksWithMatchingCoAuthor() {
        // "pratchett" appears in no title, so this only works through the author subquery
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%pratchett%", null, FIRST_PAGE);

        assertEquals(List.of("Good Omens"), titles(searchResult));
    }

    @Test
    void shouldReturnBooksWithMatchingAuthorOrTitle() {
        // "tolkien" matches Hobbit and Silmarillion by author, and the biography by title
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%tolkien%", null, FIRST_PAGE);

        assertEquals(List.of("The Hobbit", "The Silmarillion", "Tolkien: A Biography"), titles(searchResult));
    }

    @Test
    void shouldReturnBooksWithMatchingAuthorAndGenre() {
        // Query and genre are combined with AND: the biography matches "tolkien", but not the genre
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%tolkien%", "fantasy", FIRST_PAGE);

        assertEquals(List.of("The Hobbit", "The Silmarillion"), titles(searchResult));
    }

    @Test
    void shouldReturnBooksWithMatchingGenre() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre(null, "fantasy", FIRST_PAGE);

        assertEquals(List.of("Good Omens", "The Hobbit", "The Silmarillion"), titles(searchResult));
    }

    @Test
    void shouldNotMatchPartialGenre() {
        // Genre is an exact filter, not a substring search
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre(null, "fant", FIRST_PAGE);

        assertTrue(searchResult.isEmpty(), "partial genre should not match, but found " + titles(searchResult));
    }

    @Test
    void shouldFindBookWithMatchingISBN() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%0000000003%", null, FIRST_PAGE);

        assertEquals(List.of("Good Omens"), titles(searchResult));
    }

    @Test
    void shouldReturnBookWithoutAuthor() {
        // Beowulf has no authors: it must still be found (the author check is an EXISTS, not a join)
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%beowulf%", null, FIRST_PAGE);

        assertEquals(List.of("Beowulf"), titles(searchResult));
        assertTrue(searchResult.getContent().getFirst().getAuthors().isEmpty());
    }

    @Test
    void shouldReturnEmptyPageWhenNothingMatches() {
        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre("%harry potter%", null, FIRST_PAGE);

        assertTrue(searchResult.isEmpty(), "expected no results, but found " + titles(searchResult));
        assertEquals(0, searchResult.getTotalElements());
    }

    @Test
    void shouldPageResults() {
        Pageable secondPageOfTwo = PageRequest.of(1, 2, Sort.by("title"));

        Page<Book> searchResult = bookRepository.findBooksByQueryAndGenre(null, null, secondPageOfTwo);

        assertEquals(List.of("The Hobbit", "The Silmarillion"), titles(searchResult));
        assertEquals(5, searchResult.getTotalElements());
        assertEquals(3, searchResult.getTotalPages());
    }

    private static List<String> titles(Page<Book> page) {
        return page.getContent().stream().map(Book::getTitle).toList();
    }
}
