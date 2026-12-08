package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.AuthorRepository;
import io.github.janettrich.librarymanagement.copy.CopyRepository;
import io.github.janettrich.librarymanagement.copy.CopyStatus;
import io.github.janettrich.librarymanagement.exception.ConflictException;
import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {
    @Mock
    private BookRepository bookRepository;
    @Mock
    private CopyRepository copyRepository;
    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private BookService bookService;

    private static final long BOOK_ID = 1L;

    @Test
    @DisplayName("BR-11: Throw an exception while trying to delete a book with an existing copy on loan")
    void shouldFailToDeleteBookWithCopyOnLoan() {
        when(bookRepository.existsById(BOOK_ID)).thenReturn(true);
        when(copyRepository.existsByBookIdAndStatus(BOOK_ID, CopyStatus.ON_LOAN)).thenReturn(true);

        assertThrows(ConflictException.class, () -> bookService.deleteBook(BOOK_ID));
        verify(bookRepository, never()).deleteById(anyLong());
        verify(copyRepository, never()).deleteCopiesByBookId(anyLong());
    }

    @Test
    void shouldFailWhenDeletingNonExistingBook() {
        when(bookRepository.existsById(BOOK_ID)).thenReturn(false);

        assertThrows(ObjectNotFoundException.class, () -> bookService.deleteBook(BOOK_ID));
        verify(bookRepository, never()).deleteById(anyLong());
        verify(copyRepository, never()).deleteCopiesByBookId(anyLong());
    }

    @Test
    void shouldDeleteBookWithoutCopiesOnLoan() {
        when(bookRepository.existsById(BOOK_ID)).thenReturn(true);
        when(copyRepository.existsByBookIdAndStatus(BOOK_ID, CopyStatus.ON_LOAN)).thenReturn(false);

        bookService.deleteBook(BOOK_ID);

        InOrder inOrder = inOrder(bookRepository, copyRepository);
        inOrder.verify(copyRepository).deleteCopiesByBookId(BOOK_ID);
        inOrder.verify(bookRepository).deleteById(BOOK_ID);
    }
}
