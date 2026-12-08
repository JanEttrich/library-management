package io.github.janettrich.librarymanagement.copy;

import io.github.janettrich.librarymanagement.book.Book;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Copy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    private String barcode;

    @Enumerated(EnumType.STRING)
    @Setter
    private CopyStatus status;

    @Version
    private Long version;

    public Copy(Book book, String barcode) {
        this.book = book;
        this.barcode = barcode;
        this.status = CopyStatus.AVAILABLE;
    }
}
