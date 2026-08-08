package entity;

import java.util.Objects;

/** Bibliographic information shared by all physical copies of a book. */
public class Book {
    private String title;
    private String author;
    private final String isbn;
    private int publicationYear;
    private Genre genre;

    public Book(String title, String author, String isbn, int publicationYear) {
        this(title, author, isbn, publicationYear, Genre.GENERAL);
    }

    public Book(String title, String author, String isbn, int publicationYear, Genre genre) {
        this.isbn = requireText(isbn, "ISBN");
        setTitle(title);
        setAuthor(author);
        setPublicationYear(publicationYear);
        this.genre = Objects.requireNonNull(genre, "Genre must not be null");
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = requireText(title, "Title"); }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = requireText(author, "Author"); }

    public String getIsbn() { return isbn; }

    public int getPublicationYear() { return publicationYear; }
    public void setPublicationYear(int publicationYear) {
        if (publicationYear <= 0) {
            throw new IllegalArgumentException("Publication year must be positive.");
        }
        this.publicationYear = publicationYear;
    }

    public Genre getGenre() { return genre; }
    public void setGenre(Genre genre) { this.genre = Objects.requireNonNull(genre, "Genre must not be null"); }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Book book && isbn.equals(book.isbn));
    }

    @Override
    public int hashCode() { return Objects.hash(isbn); }

    @Override
    public String toString() {
        return "Book{title='%s', author='%s', isbn='%s', publicationYear=%d, genre=%s}"
                .formatted(title, author, isbn, publicationYear, genre);
    }
}
