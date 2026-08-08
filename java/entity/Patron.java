package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Patron {
    private final int id;
    private String name;
    private String phoneNumber;
    private String address;
    private final Set<String> borrowedCopyIds = new LinkedHashSet<>();
    private final List<Book> borrowingHistory = new ArrayList<>();

    public Patron(int id, String name, String phoneNumber, String address) {
        if (id <= 0) throw new IllegalArgumentException("Patron ID must be positive.");
        this.id = id;
        setName(name);
        setPhoneNumber(phoneNumber);
        setAddress(address);
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = requireText(name, "Name"); }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = requireText(phoneNumber, "Phone number"); }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = requireText(address, "Address"); }
    public Set<String> getBorrowedCopyIds() { return Collections.unmodifiableSet(borrowedCopyIds); }
    public List<Book> getBorrowingHistory() { return Collections.unmodifiableList(borrowingHistory); }

    public void borrowBook(BookCopy copy) {
        if (copy == null) throw new IllegalArgumentException("Book copy must not be null.");
        copy.markAsBorrowed();
        borrowedCopyIds.add(copy.getCopyId());
        borrowingHistory.add(copy.getBook());
    }

    public void returnBook(BookCopy copy) {
        if (copy == null || !borrowedCopyIds.contains(copy.getCopyId())) {
            throw new IllegalStateException("This copy was not borrowed by the patron.");
        }
        copy.markAsReturned();
        borrowedCopyIds.remove(copy.getCopyId());
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank.");
        return value.trim();
    }
}
