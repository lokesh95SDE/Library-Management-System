import entity.Book;
import entity.Genre;
import entity.LibraryBranch;
import entity.Patron;
import service.LibraryService;
import strategy.AuthorBasedRecommendationStrategy;

public class Main {

    public static void main(String[] args) {
        LibraryService library = new LibraryService();

        // 1. Create the catalog. ISBN identifies the title/edition, not a physical copy.
        Book cleanCode = new Book("Clean Code", "Robert C. Martin", "978-0132350884", 2008, Genre.TECHNOLOGY);
        Book effectiveJava = new Book("Effective Java", "Joshua Bloch", "978-0134685991", 2018, Genre.TECHNOLOGY);
        Book javaPuzzlers = new Book("Java Puzzlers", "Joshua Bloch", "978-0321336781", 2005, Genre.TECHNOLOGY);
        Book designPatterns = new Book("Design Patterns", "Erich Gamma", "978-0201633610", 1994, Genre.TECHNOLOGY);
        Book dune = new Book("Dune", "Frank Herbert", "978-0441172719", 1965, Genre.FICTION);

        library.addBook(cleanCode);
        library.addBook(effectiveJava);
        library.addBook(javaPuzzlers);
        library.addBook(designPatterns);
        library.addBook(dune);

        // 2. Register branches.
        library.addBranch(new LibraryBranch("CENTRAL", "Central Library", "1 Main Street"));
        library.addBranch(new LibraryBranch("WEST", "West Library", "20 Park Road"));

        // 3. Add physical copies. Each copy has a unique barcode-like copy ID.
        library.addBookCopy("CEN-001", cleanCode.getIsbn(), "CENTRAL");
        library.addBookCopy("CEN-002", effectiveJava.getIsbn(), "CENTRAL");
        library.addBookCopy("CEN-003", designPatterns.getIsbn(), "CENTRAL");
        library.addBookCopy("WST-002", javaPuzzlers.getIsbn(), "WEST");
        library.addBookCopy("WST-001", dune.getIsbn(), "WEST");

        // 4. Register patrons.
        library.addPatron(new Patron(101, "Alice", "+91-90000-00001", "Bengaluru"));
        library.addPatron(new Patron(102, "Bob", "+91-90000-00002", "Bengaluru"));

        // 5. Search the catalog and inspect starting inventory.
        System.out.println("Technology search: " + library.searchByAuthor("Joshua"));
        System.out.println("Available titles: " + library.getAvailableBooks());

        // 6. Alice borrows Central's only copy of Effective Java.
        library.checkoutBook(101, "CENTRAL", effectiveJava.getIsbn());
        System.out.println("Borrowed titles after checkout: " + library.getBorrowedBooks());

        // 7. Bob cannot borrow it, so he places a FIFO reservation.
        library.reserveBook(102, "CENTRAL", effectiveJava.getIsbn());
        System.out.println("Reservation queue: " + library.getReservations("CENTRAL", effectiveJava.getIsbn()));

        // 8. When Alice returns physical copy CEN-002, Bob is notified.
        library.returnBook(101, "CEN-002");
        System.out.println("Bob notifications: " + library.getNotificationsForPatron(102));

        // 9. Move an available copy from Central to West.
        library.transferBookCopy("CEN-003", "CENTRAL", "WEST");
        System.out.println("Available physical copies: " + library.getAvailableBookCopies().size());

        // 10. Recommendations use borrowing history. The default ranks by genre.
        System.out.println("Genre recommendations for Alice: " + library.recommendBooks(101, 3));

        // 11. Swap the algorithm at runtime: this is the Strategy pattern.
        library.setRecommendationStrategy(new AuthorBasedRecommendationStrategy());
        System.out.println("Author recommendations for Alice: " + library.recommendBooks(101, 3));
    }
}
