package io.github.janettrich.librarymanagement.copy;

import io.github.janettrich.librarymanagement.book.Book;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@AllArgsConstructor
@NoArgsConstructor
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

    private Long version;
}
