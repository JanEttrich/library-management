package io.github.janettrich.librarymanagement.book;

import io.github.janettrich.librarymanagement.author.Author;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter
    private Long id;
    private String isbn;
    private String title;
    private String description;
    private String publisher;
    private Integer publishedYear;
    private String genre;

    @ManyToMany
    @JoinTable(name = "book_authors",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    private Set<Author> authors = new HashSet<>();

    public Book(String isbn, String title, String description, String publisher, Integer publishedYear, String genre, Set<Author> authors) {
        this.isbn = isbn;
        this.title = title;
        this.description = description;
        this.publisher = publisher;
        this.publishedYear = publishedYear;
        this.genre = genre;
        this.authors = authors;
    }

    public void addAuthor(Author author) {
        authors.add(author);
    }
}
