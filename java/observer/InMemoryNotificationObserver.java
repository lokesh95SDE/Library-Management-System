package observer;

import entity.BookCopy;
import entity.Reservation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Demonstration notification channel; a real system would send email/SMS here. */
public class InMemoryNotificationObserver implements AvailabilityObserver {
    private final Map<Integer, List<String>> notificationsByPatron = new HashMap<>();

    @Override
    public void onBookAvailable(Reservation reservation, BookCopy availableCopy) {
        String message = "Reserved book '" + availableCopy.getBook().getTitle()
                + "' is now available at branch " + availableCopy.getBranchId() + ".";
        notificationsByPatron.computeIfAbsent(reservation.getPatronId(), ignored -> new ArrayList<>()).add(message);
    }

    public List<String> getNotificationsForPatron(int patronId) {
        return Collections.unmodifiableList(notificationsByPatron.getOrDefault(patronId, List.of()));
    }
}
