package strategy;

import entity.Book;
import entity.Patron;

import java.util.Collection;
import java.util.List;

/** Strategy pattern: recommendation rules can be changed without changing LibraryService. */
public interface RecommendationStrategy {
    List<Book> recommend(Patron patron, Collection<Book> availableBooks, int limit);
}
