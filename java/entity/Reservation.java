package entity;

import java.time.Instant;

/** A FIFO request for a title at a particular branch. */
public class Reservation {
    private final int patronId;
    private final String isbn;
    private final String branchId;
    private final Instant createdAt = Instant.now();

    public Reservation(int patronId, String isbn, String branchId) {
        if (patronId <= 0) throw new IllegalArgumentException("Patron ID must be positive.");
        this.patronId = patronId;
        this.isbn = requireText(isbn, "ISBN");
        this.branchId = requireText(branchId, "Branch ID");
    }

    public int getPatronId() { return patronId; }
    public String getIsbn() { return isbn; }
    public String getBranchId() { return branchId; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Reservation{patronId=%d, isbn='%s', branchId='%s'}"
                .formatted(patronId, isbn, branchId);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank.");
        return value.trim();
    }
}
