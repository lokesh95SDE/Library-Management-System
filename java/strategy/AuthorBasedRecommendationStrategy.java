package strategy;

import entity.Book;
import entity.Patron;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class AuthorBasedRecommendationStrategy implements RecommendationStrategy {
    @Override
    public List<Book> recommend(Patron patron, Collection<Book> availableBooks, int limit) {
        if (limit <= 0) throw new IllegalArgumentException("Recommendation limit must be positive.");

        Map<String, Long> authorScores = patron.getBorrowingHistory().stream()
                .collect(Collectors.groupingBy(Book::getAuthor, Collectors.counting()));
        
        Set<String> borrowedIsbns = patron.getBorrowingHistory().stream()
                .map(Book::getIsbn)
                .collect(Collectors.toSet());

        return availableBooks.stream()
                .filter(book -> !borrowedIsbns.contains(book.getIsbn()))
                .sorted(Comparator
                        .comparingLong((Book book) -> authorScores.getOrDefault(book.getAuthor(), 0L))
                        .reversed()
                        .thenComparing(Book::getTitle))
                .limit(limit)
                .toList();
    }
}
