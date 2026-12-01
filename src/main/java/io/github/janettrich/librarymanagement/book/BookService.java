package io.github.janettrich.librarymanagement.book;

import org.springframework.stereotype.Service;

@Service
public class BookService {
    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public BookDTO retrieveBook(long id) {
        Book book = bookRepository.findById(id).orElse(null);
        if (book != null) {
            return BookDTO.fromBook(book);
        }
        return null;
    }

    public void createBook(BookDTO bookDTO) {
        //bookRepository.save();
    }

    public void deleteBook(long id) {
        bookRepository.deleteById(id);
    }
}
