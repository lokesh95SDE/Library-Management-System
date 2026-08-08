# Library Management System Design

## Scope

This is an in-memory Java application. It intentionally has no database, web API, or framework dependency.

## Domain model

- `Book` is catalog information for a title/edition and is identified by ISBN.
- `BookCopy` is a single physical copy. Its `copyId` is unique, it is either available or borrowed, and it belongs to one branch.
- `LibraryBranch` owns the collection of physical copies held at that branch.
- `Patron` owns its contact details, current borrowed copy IDs, and borrowing history.
- `Reservation` records a FIFO request for an ISBN at a specific branch.
- `LibraryService` coordinates operations across these entities.

Separating `Book` from `BookCopy` is necessary because different physical copies may have the same ISBN and be located at different branches.

## Collections

- `Map<String, Book>`: fast ISBN lookup.
- `Map<String, BookCopy>`: fast physical-copy lookup.
- `Map<String, LibraryBranch>`: fast branch lookup.
- `Map<Integer, Patron>`: fast patron lookup.
- `Map<String, Queue<Reservation>>`: FIFO reservations for a branch/ISBN combination.
- `LinkedHashSet<String>`: prevents duplicate borrowed-copy IDs while keeping predictable order.

## Lending and transfer rules

Checkout changes the selected `BookCopy` from available to borrowed and records its ID on the patron. Return reverses that state. A borrowed copy cannot be transferred or removed.

A transfer removes an available copy from the source branch, changes its branch ID, then adds it to the destination branch. The global copy map remains unchanged because it refers to the same physical copy object.

## Design patterns

### Observer

`AvailabilityObserver` represents a notification listener. On return, `LibraryService` removes the next reservation from the FIFO queue and calls each observer. `InMemoryNotificationObserver` is the current delivery implementation. It can later be replaced by email, SMS, or a UI notification without changing reservation logic.

### Strategy

`RecommendationStrategy` isolates the ranking algorithm. `GenreBasedRecommendationStrategy` is the default; `AuthorBasedRecommendationStrategy` is an alternative. `LibraryService.setRecommendationStrategy(...)` changes the behaviour without changing the service code.

## SOLID decisions

- **Single Responsibility:** entities protect their own state; the service coordinates use cases; strategies rank recommendations; observers deliver notifications.
- **Open/Closed:** new recommendation algorithms and notification channels can be added through interfaces.
- **Dependency Inversion:** the service depends on `RecommendationStrategy` and `AvailabilityObserver` abstractions rather than concrete ranking/delivery logic.

## Limitations

Reservations notify the first waiting patron when a copy returns; they do not temporarily lock the copy. A production system would add reservation expiry, a pickup window, authentication, persistence, and concurrency handling.
