package io.github.janettrich.librarymanagement.copy;

import io.github.janettrich.librarymanagement.book.BookRepository;
import io.github.janettrich.librarymanagement.exception.ObjectNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CopyService {
    private final CopyRepository copyRepository;
    private final BookRepository bookRepository;

    public CopyService(CopyRepository copyRepository, BookRepository bookRepository) {
        this.copyRepository = copyRepository;
        this.bookRepository = bookRepository;
    }

    @Transactional(readOnly = true)
    public CopyResponse retrieveCopy(long copyId) {
        Copy copy = copyRepository.findById(copyId).orElseThrow(() -> new ObjectNotFoundException("Copy with given id " + copyId + " does not exist"));

        return CopyResponse.fromCopy(copy);
    }

    @Transactional(readOnly = true)
    public List<CopyResponse> retrieveCopies(long bookId) {
        if (!bookRepository.existsById(bookId)) {
            throw new ObjectNotFoundException("Book with given id " + bookId + " does not exist");
        }

        List<Copy> copies = copyRepository.findCopiesByBookId(bookId);

        return copies.stream().map(CopyResponse::fromCopy).toList();
    }

    @Transactional
    public void changeCopyStatus(long copyId, CopyStatusRequest copyRequest) {
        Copy copy = copyRepository.findById(copyId).orElseThrow(() -> new ObjectNotFoundException("Could not find book copy with given id " + copyId));

        copy.setStatus(copyRequest.status());
        copyRepository.save(copy);
    }
}
