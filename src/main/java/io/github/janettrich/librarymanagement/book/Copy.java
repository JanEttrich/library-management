package io.github.janettrich.librarymanagement.book;

import jakarta.persistence.*;

@Entity
public class Copy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    private String barcode;

    @Enumerated(EnumType.STRING)
    private CopyStatus status;

    private long version;
}
