package service;

import entity.Book;
import entity.BookCopy;
import entity.LibraryBranch;
import entity.Patron;
import entity.Reservation;
import observer.AvailabilityObserver;
import observer.InMemoryNotificationObserver;
import strategy.GenreBasedRecommendationStrategy;
import strategy.RecommendationStrategy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

/** Coordinates the in-memory catalog, branch inventories, lending, and reservations. */
public class LibraryService {
    private final Map<String, Book> booksByIsbn = new HashMap<>();
    private final Map<Integer, Patron> patronsById = new HashMap<>();
    private final Map<String, LibraryBranch> branchesById = new HashMap<>();
    private final Map<String, BookCopy> copiesById = new HashMap<>();

    private final Map<String, Queue<Reservation>> reservationsByBranchAndIsbn = new HashMap<>();
    private final List<AvailabilityObserver> availabilityObservers = new ArrayList<>();
    private final InMemoryNotificationObserver notificationObserver = new InMemoryNotificationObserver();
    private RecommendationStrategy recommendationStrategy = new GenreBasedRecommendationStrategy();

    public LibraryService() {
        availabilityObservers.add(notificationObserver);
    }

    // Catalog management
    public void addBook(Book book) {
        Objects.requireNonNull(book, "Book must not be null");
        if (booksByIsbn.putIfAbsent(book.getIsbn(), book) != null) {
            throw new IllegalArgumentException("A book with ISBN " + book.getIsbn() + " already exists.");
        }
    }

    public void removeBook(String isbn) {
        Book book = getRequiredBook(isbn);
        boolean hasCopies = copiesById.values().stream().anyMatch(copy -> copy.getBook().equals(book));
        if (hasCopies) throw new IllegalStateException("Remove all physical copies before removing a catalog book.");
        booksByIsbn.remove(book.getIsbn());
    }

    public void updateBook(String isbn, String title, String author, int year) {
        Book book = getRequiredBook(isbn);
        book.setTitle(title);
        book.setAuthor(author);
        book.setPublicationYear(year);
    }

    public Book searchByIsbn(String isbn) { return getRequiredBook(isbn); }

    public List<Book> searchByTitle(String title) {
        String query = requireText(title, "Title").toLowerCase(Locale.ROOT);
        return booksByIsbn.values().stream()
                .filter(book -> book.getTitle().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<Book> searchByAuthor(String author) {
        String query = requireText(author, "Author").toLowerCase(Locale.ROOT);
        return booksByIsbn.values().stream()
                .filter(book -> book.getAuthor().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    // Patron management
    public void addPatron(Patron patron) {
        Objects.requireNonNull(patron, "Patron must not be null");
        if (patronsById.putIfAbsent(patron.getId(), patron) != null) {
            throw new IllegalArgumentException("A patron with ID " + patron.getId() + " already exists.");
        }
    }

    public void updatePatron(int patronId, String name, String phoneNumber, String address) {
        Patron patron = getRequiredPatron(patronId);
        patron.setName(name);
        patron.setPhoneNumber(phoneNumber);
        patron.setAddress(address);
    }

    // Multi-branch inventory
    public void addBranch(LibraryBranch branch) {
        Objects.requireNonNull(branch, "Branch must not be null");
        if (branchesById.putIfAbsent(branch.getBranchId(), branch) != null) {
            throw new IllegalArgumentException("A branch with ID " + branch.getBranchId() + " already exists.");
        }
    }

    public void addBookCopy(String copyId, String isbn, String branchId) {
        BookCopy copy = new BookCopy(copyId, getRequiredBook(isbn), requireText(branchId, "Branch ID"));
        addBookCopy(copy);
    }

    public void addBookCopy(BookCopy copy) {
        Objects.requireNonNull(copy, "Book copy must not be null");
        if (!booksByIsbn.containsKey(copy.getBook().getIsbn())) {
            throw new IllegalArgumentException("Add the catalog book before adding a physical copy.");
        }
        LibraryBranch branch = getRequiredBranch(copy.getBranchId());
        if (copiesById.putIfAbsent(copy.getCopyId(), copy) != null) {
            throw new IllegalArgumentException("A copy with ID " + copy.getCopyId() + " already exists.");
        }
        branch.addBookCopy(copy);
    }

    public void transferBookCopy(String copyId, String sourceBranchId, String destinationBranchId) {
        String sourceId = requireText(sourceBranchId, "Source branch ID");
        String destinationId = requireText(destinationBranchId, "Destination branch ID");
        if (sourceId.equals(destinationId)) throw new IllegalArgumentException("Source and destination branches must differ.");

        LibraryBranch source = getRequiredBranch(sourceId);
        LibraryBranch destination = getRequiredBranch(destinationId);
        BookCopy copy = getRequiredCopy(copyId);
        if (!source.containsCopy(copy.getCopyId())) {
            throw new IllegalArgumentException("The copy does not belong to the source branch.");
        }
        if (!copy.isAvailable()) throw new IllegalStateException("A borrowed copy cannot be transferred.");

        source.removeBookCopy(copy.getCopyId());
        copy.moveToBranch(destination.getBranchId());
        destination.addBookCopy(copy);
    }

    // Lending
    public void checkoutBook(int patronId, String isbn) {
        BookCopy copy = findAvailableCopy(requireText(isbn, "ISBN"), null);
        checkoutCopy(patronId, copy);
    }

    public void checkoutBook(int patronId, String branchId, String isbn) {
        BookCopy copy = findAvailableCopy(requireText(isbn, "ISBN"), requireText(branchId, "Branch ID"));
        checkoutCopy(patronId, copy);
    }

    public void returnBook(int patronId, String copyId) {
        Patron patron = getRequiredPatron(patronId);
        BookCopy copy = getRequiredCopy(copyId);
        patron.returnBook(copy);
        notifyNextReservation(copy);
    }

    // Reservation / Observer pattern
    public void reserveBook(int patronId, String branchId, String isbn) {
        Patron patron = getRequiredPatron(patronId);
        String validBranchId = requireText(branchId, "Branch ID");
        String validIsbn = getRequiredBook(isbn).getIsbn();
        getRequiredBranch(validBranchId);

        if (hasAvailableCopy(validIsbn, validBranchId)) {
            throw new IllegalStateException("A copy is available now; check it out instead of reserving it.");
        }

        String key = reservationKey(validBranchId, validIsbn);
        Queue<Reservation> queue = reservationsByBranchAndIsbn.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        boolean alreadyReserved = queue.stream().anyMatch(reservation -> reservation.getPatronId() == patron.getId());
        if (alreadyReserved) throw new IllegalStateException("Patron already has a reservation for this title at this branch.");
        queue.offer(new Reservation(patron.getId(), validIsbn, validBranchId));
    }

    public List<Reservation> getReservations(String branchId, String isbn) {
        Queue<Reservation> queue = reservationsByBranchAndIsbn.getOrDefault(
                reservationKey(requireText(branchId, "Branch ID"), requireText(isbn, "ISBN")), new ArrayDeque<>());
        return List.copyOf(queue);
    }

    public void addAvailabilityObserver(AvailabilityObserver observer) {
        availabilityObservers.add(Objects.requireNonNull(observer, "Observer must not be null"));
    }

    public List<String> getNotificationsForPatron(int patronId) {
        return notificationObserver.getNotificationsForPatron(patronId);
    }

    // Inventory and recommendations / Strategy pattern
    public List<BookCopy> getAvailableBookCopies() {
        return copiesById.values().stream().filter(BookCopy::isAvailable).toList();
    }

    public List<BookCopy> getBorrowedBookCopies() {
        return copiesById.values().stream().filter(copy -> !copy.isAvailable()).toList();
    }

    public List<Book> getAvailableBooks() { return distinctBooks(getAvailableBookCopies()); }
    public List<Book> getBorrowedBooks() { return distinctBooks(getBorrowedBookCopies()); }

    public void setRecommendationStrategy(RecommendationStrategy recommendationStrategy) {
        this.recommendationStrategy = Objects.requireNonNull(recommendationStrategy, "Recommendation strategy must not be null");
    }

    public List<Book> recommendBooks(int patronId, int limit) {
        return recommendationStrategy.recommend(getRequiredPatron(patronId), getAvailableBooks(), limit);
    }

    private void checkoutCopy(int patronId, BookCopy copy) {
        getRequiredPatron(patronId).borrowBook(copy);
    }

    private BookCopy findAvailableCopy(String isbn, String branchId) {
        getRequiredBook(isbn);
        return copiesById.values().stream()
                .filter(BookCopy::isAvailable)
                .filter(copy -> copy.getBook().getIsbn().equals(isbn))
                .filter(copy -> branchId == null || copy.getBranchId().equals(branchId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No available copy exists for ISBN " + isbn + "."));
    }

    private boolean hasAvailableCopy(String isbn, String branchId) {
        return copiesById.values().stream()
                .anyMatch(copy -> copy.isAvailable() && copy.getBook().getIsbn().equals(isbn)
                        && copy.getBranchId().equals(branchId));
    }

    private void notifyNextReservation(BookCopy copy) {
        String key = reservationKey(copy.getBranchId(), copy.getBook().getIsbn());
        Queue<Reservation> queue = reservationsByBranchAndIsbn.get(key);
        if (queue == null || queue.isEmpty()) return;

        Reservation nextReservation = queue.poll();
        availabilityObservers.forEach(observer -> observer.onBookAvailable(nextReservation, copy));
        if (queue.isEmpty()) reservationsByBranchAndIsbn.remove(key);
    }

    private List<Book> distinctBooks(List<BookCopy> copies) {
        Set<Book> uniqueBooks = new LinkedHashSet<>();
        copies.forEach(copy -> uniqueBooks.add(copy.getBook()));
        return List.copyOf(uniqueBooks);
    }

    private Book getRequiredBook(String isbn) {
        String validIsbn = requireText(isbn, "ISBN");
        Book book = booksByIsbn.get(validIsbn);
        if (book == null) throw new IllegalArgumentException("No book found with ISBN " + validIsbn + ".");
        return book;
    }

    private Patron getRequiredPatron(int patronId) {
        if (patronId <= 0) throw new IllegalArgumentException("Patron ID must be positive.");
        Patron patron = patronsById.get(patronId);
        if (patron == null) throw new IllegalArgumentException("No patron found with ID " + patronId + ".");
        return patron;
    }

    private LibraryBranch getRequiredBranch(String branchId) {
        String validBranchId = requireText(branchId, "Branch ID");
        LibraryBranch branch = branchesById.get(validBranchId);
        if (branch == null) throw new IllegalArgumentException("No branch found with ID " + validBranchId + ".");
        return branch;
    }

    private BookCopy getRequiredCopy(String copyId) {
        String validCopyId = requireText(copyId, "Copy ID");
        BookCopy copy = copiesById.get(validCopyId);
        if (copy == null) throw new IllegalArgumentException("No book copy found with ID " + validCopyId + ".");
        return copy;
    }

    private String reservationKey(String branchId, String isbn) { return branchId + "::" + isbn; }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank.");
        return value.trim();
    }
}
