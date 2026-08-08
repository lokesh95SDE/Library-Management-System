package observer;

import entity.BookCopy;
import entity.Reservation;

/** Observer pattern: listeners react when a reserved title becomes available. */
public interface AvailabilityObserver {
    void onBookAvailable(Reservation reservation, BookCopy availableCopy);
}
