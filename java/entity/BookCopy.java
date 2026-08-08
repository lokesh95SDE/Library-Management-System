package entity;

import java.util.Objects;

/** One lendable physical copy of a catalogued book. */
public class BookCopy {
    private final String copyId;
    private final Book book;
    private String branchId;
    private boolean available = true;

    public BookCopy(String copyId, Book book, String branchId) {
        this.copyId = requireText(copy Id, "Copy ID");
        this.book = Objects.requireNonNull(book, "Book must not be null");
        this.branchId = requireText(branchId, "Branch ID");
    }

    public String getCopyId() { return copyId; }
    public Book getBook() { return book; }
    public String getBranchId() { return branchId; }
    public boolean isAvailable() { return available; }

    public void markAsBorrowed() {
        if (!available) {
            throw new IllegalStateException("Book copy is already borrowed.");
        }
        available = false;
    }

    public void markAsReturned() {
        if (available) {
            throw new IllegalStateException("Book copy is already available.");
        }
        available = true;
    }

    public void moveToBranch(String newBranchId) {
        if (!available) {
            throw new IllegalStateException("A borrowed book copy cannot be transferred.");
        }
        branchId = requireText(newBranchId, "Branch ID");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank.");
        return value.trim();
    }
}
