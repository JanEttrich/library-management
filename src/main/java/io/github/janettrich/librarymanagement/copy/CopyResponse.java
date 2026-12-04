package io.github.janettrich.librarymanagement.copy;

import io.github.janettrich.librarymanagement.book.Book;

public record CopyResponse(Long id, String bookTitle, String isbn, String barcode, CopyStatus status, Long version) {
    
    public static CopyResponse fromCopy(Copy copy) {
        Book book = copy.getBook();
        return new CopyResponse(copy.getId(), book.getTitle(), book.getIsbn(), copy.getBarcode(), copy.getStatus(), copy.getVersion());
    }
}
