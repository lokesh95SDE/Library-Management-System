package entity;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class LibraryBranch {
    private final String branchId;
    private final String name;
    private final String address;
    private final Map<String, BookCopy> copiesById = new LinkedHashMap<>();

    public LibraryBranch(String branchId, String name, String address) {
        this.branchId = requireText(branchId, "Branch ID");
        this.name = requireText(name, "Branch name");
        this.address = requireText(address, "Branch address");
    }

    public String getBranchId() { return branchId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public Collection<BookCopy> getBookCopies() { return Collections.unmodifiableCollection(copiesById.values()); }
    public boolean containsCopy(String copyId) { return copiesById.containsKey(copyId); }

    public void addBookCopy(BookCopy copy) {
        if (copy == null || copiesById.putIfAbsent(copy.getCopyId(), copy) != null) {
            throw new IllegalArgumentException("The copy is invalid or already belongs to this branch.");
        }
    }

    public BookCopy removeBookCopy(String copyId) {
        BookCopy copy = copiesById.remove(copyId);
        if (copy == null) throw new IllegalArgumentException("Copy does not belong to this branch.");
        return copy;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank.");
        return value.trim();
    }
}
