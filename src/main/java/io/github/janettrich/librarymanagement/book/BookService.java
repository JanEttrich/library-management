package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.Author;
import io.github.janettrich.librarymanagement.author.AuthorRepository;
import io.github.janettrich.librarymanagement.author.AuthorRequest;
import io.github.janettrich.librarymanagement.copy.*;
import io.github.janettrich.librarymanagement.exception.BadRequestException;
import io.github.janettrich.librarymanagement.exception.ConflictException;
import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookService {
    private final BookRepository bookRepository;
    private final CopyRepository copyRepository;
    private final AuthorRepository authorRepository;

    public BookService(BookRepository bookRepository, CopyRepository copyRepository, AuthorRepository authorRepository) {
        this.bookRepository = bookRepository;
        this.copyRepository = copyRepository;
        this.authorRepository = authorRepository;
    }

    /**
     * Book fields clients may sort the search by.
     */
    private static final Set<String> SORTABLE_PROPERTIES = Set.of("title", "isbn", "publisher", "publishedYear", "genre");

    private static void validateSort(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '%s'. Allowed: %s"
                        .formatted(order.getProperty(), String.join(", ", new TreeSet<>(SORTABLE_PROPERTIES))));
            }
        }
    }

    /**
     * Retrieves all books (paged) with the given genre where the isbn/author/title matches the given query.
     *
     * @param query    (Sub-)String to check for in the books ISBN, author or title
     * @param genre    Genre to check for the book
     * @param pageable Contains page information
     * @return Page of filtered books
     */
    @Transactional(readOnly = true)
    public Page<BookResponse> retrieveBooks(String query, String genre, Pageable pageable) {
        validateSort(pageable.getSort());

        query = StringUtils.hasText(query) ? "%" + query.toLowerCase() + "%" : null;
        genre = StringUtils.hasText(genre) ? genre.toLowerCase() : null;

        Page<Book> page = bookRepository.findBooksByQueryAndGenre(query, genre, pageable);
        List<Long> bookIds = page.map(Book::getId).toList();

        // Load all authors for the given books to avoid N+1-problem later when calling fromBook()
        bookRepository.findAllWithAuthorsByIdIn(bookIds);

        // Retrieve copy count for each book
        List<CopyCount> copyCount = copyRepository.countByBookIds(bookIds, CopyStatus.AVAILABLE);
        Map<Long, Long> copyCountMap = copyCount.stream().collect(Collectors.toMap(CopyCount::bookId, CopyCount::count));

        return page.map(book -> BookResponse.fromBook(book, Math.toIntExact(copyCountMap.getOrDefault(book.getId(), 0L))));
    }

    @Transactional(readOnly = true)
    public BookResponse retrieveBook(long id) {
        Book book = bookRepository.findBookWithAuthorsById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Could not find a book with given id " + id));

        int copyCount = copyRepository.findCopiesByBookIdAndStatus(id, CopyStatus.AVAILABLE).size();
        return BookResponse.fromBook(book, copyCount);
    }

    @Transactional
    public BookResponse createBook(BookRequest bookRequest) {
        if (bookRepository.existsBookByIsbn(bookRequest.isbn())) {
            throw new ConflictException("Book with given ISBN " + bookRequest.isbn() + " already exists");
        }

        Book book = bookRequest.toBook();
        for (AuthorRequest authorRequest : bookRequest.authors()) {
            Author author = authorRepository.findByNameAndBirthDate(authorRequest.name(), authorRequest.birthDate())
                    .orElseGet(() -> authorRepository.save(new Author(authorRequest.name(), authorRequest.birthDate())));
            book.addAuthor(author);
        }

        Book newBook = bookRepository.save(book);
        return BookResponse.fromBook(newBook, 0);
    }

    @Transactional
    public BookResponse updateBook(long id, BookRequest bookRequest) {
        if (!bookRepository.existsById(id)) {
            throw new ObjectNotFoundException("Book with given id " + id + " does not exist");
        }

        if (bookRepository.existsByIsbnAndIdNot(bookRequest.isbn(), id)) {
            throw new ConflictException("Book with given ISBN " + bookRequest.isbn() + " already exists");
        }

        Book book = bookRequest.toBook();
        book.setId(id);

        for (AuthorRequest authorRequest : bookRequest.authors()) {
            Author author = authorRepository.findByNameAndBirthDate(authorRequest.name(), authorRequest.birthDate())
                    .orElseGet(() -> authorRepository.save(new Author(authorRequest.name(), authorRequest.birthDate())));
            book.addAuthor(author);
        }

        Book newBook = bookRepository.save(book);

        int copyCount = copyRepository.findCopiesByBookIdAndStatus(id, CopyStatus.AVAILABLE).size();
        return BookResponse.fromBook(newBook, copyCount);
    }

    /**
     * Deletes the book with the given id and all of its copies. If an existing copy is on loan, this method will throw an exception.
     *
     * @param id ID of the book to delete
     */
    @Transactional
    public void deleteBook(long id) {
        if (!bookRepository.existsById(id)) {
            throw new ObjectNotFoundException("Book with given id " + id + " does not exist");
        }

        if (copyRepository.existsByBookIdAndStatus(id, CopyStatus.ON_LOAN)) {
            throw new ConflictException("Book with given id " + id + " has existing copies on loan and cannot be deleted");
        }

        copyRepository.deleteCopiesByBookId(id);
        bookRepository.deleteById(id);
    }

    @Transactional
    public CopyResponse addCopy(long bookId) {
        Book book = bookRepository.findBookWithAuthorsById(bookId)
                .orElseThrow(() -> new ObjectNotFoundException("Could not find a book with given id " + bookId));

        String barcode = UUID.randomUUID().toString();
        Copy copy = new Copy(book, barcode);
        Copy newCopy = copyRepository.save(copy);

        return CopyResponse.fromCopy(newCopy);
    }
}
